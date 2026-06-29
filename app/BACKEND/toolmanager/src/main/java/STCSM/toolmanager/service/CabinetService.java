package STCSM.toolmanager.service;

import STCSM.toolmanager.client.CabinetHardwareClient;
import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.dto.*;
import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.ClearanceReport;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.ClearanceReportRepository;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.model.Employee;
import org.springframework.security.access.AccessDeniedException;

import STCSM.toolmanager.security.AuditService;
import STCSM.toolmanager.infrastructure.JsonPayloadSerializer;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Service for managing cabinets and their operations. */
@Service
@RequiredArgsConstructor
public class CabinetService {

    private static final Logger log = LoggerFactory.getLogger(CabinetService.class);

    private final CabinetRepository cabinetRepository;
    private final CabinetHardwareClient hardwareClient;
    private final AllocationRepository allocationRepository;
    private final ClearanceReportRepository clearanceReportRepository;
    private final EmployeeRepository employeeRepository;
    private final ShiftService shiftService;
    private final ApplicationEventPublisher eventPublisher;
    private final OutboxService outboxService;
    private final AuditService auditService;
    private final JsonPayloadSerializer jsonPayloadSerializer;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    /** Retrieves all cabinets. */
    public List<Cabinet> getAll() {
        return cabinetRepository.findAll();
    }

    /** Retrieves a cabinet by its ID. */
    public Cabinet getById(String id) {
        return cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
    }

    /** Checks if a cabinet exists by ID. */
    public boolean exists(String id) {
        return cabinetRepository.existsById(id);
    }

    /** Creates a new cabinet. */
    @Transactional
    public Cabinet create(CreateCabinetRequest req) {
        Cabinet cabinet = new Cabinet();
        cabinet.setId(req.id());
        cabinet.setLocation(req.location());
        cabinet.setMacAddress(req.macAddress());
        cabinet.setCapacity(req.capacity());
        cabinet.setIpAddress(req.ipAddress());
        cabinet.setNetworkStatus(Cabinet.NetworkStatus.OFFLINE);

        Cabinet saved = cabinetRepository.save(cabinet);
        outboxService.append(new AdminActionEvent(
                "CABINET_CREATED", "Cabinet", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_CREATED");
        return saved;
    }

    /** Updates an existing cabinet. */
    @Transactional
    public Cabinet update(String id, UpdateCabinetRequest req) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
        
        cabinet.setLocation(req.location());
        cabinet.setMacAddress(req.macAddress());
        cabinet.setCapacity(req.capacity());
        cabinet.setIpAddress(req.ipAddress());

        Cabinet saved = cabinetRepository.save(cabinet);
        outboxService.append(new AdminActionEvent(
                "CABINET_UPDATED", "Cabinet", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_UPDATED");
        return saved;
    }

    /** Marks a cabinet as deleted. */
    @Transactional
    public void delete(String id) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
        cabinet.setDeletedAt(LocalDateTime.now());
        cabinetRepository.save(cabinet);
        outboxService.append(new AdminActionEvent(
                "CABINET_DELETED", "Cabinet", id,
                jsonPayloadSerializer.serialize(cabinet), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_DELETED");
    }

    /** Sends a remote lock command to the cabinet. */
    @Transactional
    public CabinetLockResultDTO lockCabinet(String id, String actor, HttpServletRequest request) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));


        String lockResult = hardwareClient.sendLockCommand(cabinet.getIpAddress(), id);
        CabinetLockResultDTO result = new CabinetLockResultDTO(cabinet, lockResult);

        boolean success = lockResult != null && lockResult.startsWith("ok");
        if (success) {
            cabinet.setLocked(true);
            cabinetRepository.save(cabinet);
            auditService.log(actor, "REMOTE_LOCK", "CABINET_" + id, "SUCCESS", "Remote lock command sent successfully", request);
            messagingTemplate.convertAndSend("/topic/updates", "CABINET_LOCKED");
        } else {
            auditService.log(actor, "REMOTE_LOCK", "CABINET_" + id, "FAILURE", "Remote lock failed: " + lockResult, request);
        }

        return result;
    }

    /** Sends a remote unlock command to the cabinet. */
    @Transactional
    public CabinetLockResultDTO unlockCabinet(String id, String actor, HttpServletRequest request) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));

        // SECURITY CHECK: Verify if actor is allowed to open cabinet based on shift TBAC
        Employee employee = employeeRepository.findByUsername(actor).orElse(null);
        if (employee != null && employee.getRole() == Employee.Role.TECHNICIAN) {
            boolean inShift = shiftService.isEmployeeInActiveShift(employee.getId(), LocalDateTime.now());
            if (!inShift) {
                auditService.log(actor, "REMOTE_UNLOCK", "CABINET_" + id, "SECURITY_VIOLATION", "Access denied: Technician not in an active shift.", request);
                throw new AccessDeniedException("Access denied: You are not in an active shift.");
            }
        }

        String unlockResult = hardwareClient.sendUnlockCommand(cabinet.getIpAddress(), id);
        CabinetLockResultDTO result = new CabinetLockResultDTO(cabinet, unlockResult);

        boolean success = unlockResult != null && unlockResult.startsWith("ok");
        if (success) {
            cabinet.setLocked(false);
            cabinetRepository.save(cabinet);
            auditService.log(actor, "REMOTE_UNLOCK", "CABINET_" + id, "SUCCESS", "Remote unlock command sent successfully", request);
            messagingTemplate.convertAndSend("/topic/updates", "CABINET_UNLOCKED");
        } else {
            auditService.log(actor, "REMOTE_UNLOCK", "CABINET_" + id, "FAILURE", "Remote unlock failed: " + unlockResult, request);
        }

        return result;
    }

    /** Registers a heartbeat signal from a cabinet. */
    @Transactional
    public void registerHeartbeat(String id) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
        cabinet.recordHeartbeat(LocalDateTime.now());
        cabinetRepository.save(cabinet);
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_HEARTBEAT");
    }

    /** Generates a clearance report for a cabinet. */
    @Transactional
    public ClearanceReportDTO generateClearanceReport(String id, String generatedBy, HttpServletRequest request) {
        if (!cabinetRepository.existsById(id)) {
            throw new EntityNotFoundException("Cabinet not found with id: " + id);
        }

        List<Allocation> active = allocationRepository.findActiveAllocationsByCabinetId(id);

        List<MissingToolDTO> missing = active.stream()
                .filter(a -> a.getTool().getStatus() != Tool.ToolStatus.IN_CABINET)
                .map(a -> new MissingToolDTO(
                        a.getTool().getId(),
                        a.getTool().getDescription(),
                        a.getTool().getStatus().name()
                ))
                .toList();

        boolean cleared = missing.isEmpty();
        ClearanceReport report = ClearanceReport.create(id, generatedBy, cleared, active.size(), missing.size());
        clearanceReportRepository.save(report);

        if (cleared) {
            auditService.log(generatedBy, "EMIT_CLEARANCE_REPORT", "CABINET_" + id, "SUCCESS", "Cabinet successfully cleared.", request);
        } else {
            auditService.log(generatedBy, "EMIT_CLEARANCE_REPORT", "CABINET_" + id, "FAILURE", "Cabinet clearance failed. " + missing.size() + " missing tools.", request);
        }

        return new ClearanceReportDTO(
                report.getId(),
                report.getCabinetId(),
                report.getGeneratedAt(),
                report.getGeneratedBy(),
                report.isCleared(),
                report.getTotalAllocated(),
                missing
        );
    }

    /** Logs when a cabinet is opened. */
    @Transactional
    public void registerCabinetOpen(String id, CabinetOpenEventDTO event, HttpServletRequest request) {
        auditService.log(id, "CABINET_OPEN", "CABINET_" + id, "SUCCESS", "Opened by " + event.getEmployeeId(), request);
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_OPEN");
    }

    /** Logs a successful cabinet closure. */
    @Transactional
    public void logCabinetCloseSuccess(String id, String employeeId, HttpServletRequest request) {
        auditService.log(id, "CABINET_CLOSE", "CABINET_" + id, "SUCCESS", "Closed by " + employeeId + ". Inventory updated via CQRS.", request);
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_CLOSE");
    }

    /** Logs a failed cabinet closure attempt. */
    @Transactional
    public void logCabinetCloseFailure(String id, String message, HttpServletRequest request) {
        auditService.log(id, "CABINET_CLOSE_ATTEMPT", "CABINET_" + id, "FAILURE", message, request);
    }
}
