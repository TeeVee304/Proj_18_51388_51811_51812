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

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service encapsulating business rules for cabinets.
 * Handles operations related to cabinet management, clearance reports, and hardware interactions.
 */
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

    private static final String HEX_CHARS = "0123456789ABCDEF";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private String generateHmacSecret() {
        StringBuilder sb = new StringBuilder(64);
        for (int i = 0; i < 64; i++) {
            sb.append(HEX_CHARS.charAt(SECURE_RANDOM.nextInt(HEX_CHARS.length())));
        }
        return sb.toString();
    }

    /**
     * Retrieves all cabinets.
     *
     * @return a list of all cabinets
     */
    public List<Cabinet> getAll() {
        return cabinetRepository.findAll();
    }

    /**
     * Retrieves a cabinet by its ID.
     *
     * @param id the cabinet ID
     * @return the Cabinet entity
     * @throws EntityNotFoundException if the cabinet is not found
     */
    public Cabinet getById(String id) {
        return cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
    }

    /**
     * Checks if a cabinet exists.
     *
     * @param id the cabinet ID
     * @return true if the cabinet exists, false otherwise
     */
    public boolean exists(String id) {
        return cabinetRepository.existsById(id);
    }

    /**
     * Creates a new cabinet with default OFFLINE network status.
     *
     * @param req the creation request containing cabinet details
     * @return the saved Cabinet entity
     */
    @Transactional
    public Cabinet create(CreateCabinetRequest req) {
        Cabinet cabinet = new Cabinet();
        cabinet.setId(req.id());
        cabinet.setLocation(req.location());
        cabinet.setMacAddress(req.macAddress());
        cabinet.setCapacity(req.capacity());
        cabinet.setIpAddress(req.ipAddress());
        cabinet.setNetworkStatus(Cabinet.NetworkStatus.OFFLINE);
        cabinet.setHmacSecret(req.hmacSecret() != null && !req.hmacSecret().isBlank()
                ? req.hmacSecret() : generateHmacSecret());

        Cabinet saved = cabinetRepository.save(cabinet);
        outboxService.append(new AdminActionEvent(
                "CABINET_CREATED", "Cabinet", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_CREATED");
        return saved;
    }

    /**
     * Updates an existing cabinet's details.
     *
     * @param id  the cabinet ID
     * @param req the update request containing new details
     * @return the updated Cabinet entity
     * @throws EntityNotFoundException if the cabinet is not found
     */
    @Transactional
    public Cabinet update(String id, UpdateCabinetRequest req) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
        
        cabinet.setLocation(req.location());
        cabinet.setMacAddress(req.macAddress());
        cabinet.setCapacity(req.capacity());
        cabinet.setIpAddress(req.ipAddress());
        if (req.hmacSecret() != null && !req.hmacSecret().isBlank()) {
            cabinet.setHmacSecret(req.hmacSecret());
        }

        Cabinet saved = cabinetRepository.save(cabinet);
        outboxService.append(new AdminActionEvent(
                "CABINET_UPDATED", "Cabinet", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_UPDATED");
        return saved;
    }

    /**
     * Soft deletes a cabinet by setting its deletedAt timestamp.
     *
     * @param id the cabinet ID
     * @throws EntityNotFoundException if the cabinet is not found
     */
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

    /**
     * Sends a remote lock command to the cabinet hardware and updates its state.
     *
     * @param id      the cabinet ID
     * @param actor   the username of the employee initiating the lock
     * @param request the HTTP request context for audit logging
     * @return a DTO containing the result of the lock operation
     * @throws EntityNotFoundException if the cabinet is not found
     */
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

    /**
     * Sends a remote unlock command to the cabinet hardware.
     * Validates technician shift requirements before executing the unlock command.
     *
     * @param id      the cabinet ID
     * @param actor   the username of the employee initiating the unlock
     * @param request the HTTP request context for audit logging
     * @return a DTO containing the result of the unlock operation
     * @throws AccessDeniedException   if a technician attempts to unlock outside an active shift
     * @throws EntityNotFoundException if the cabinet is not found
     */
    @Transactional
    public CabinetLockResultDTO unlockCabinet(String id, String actor, HttpServletRequest request) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));

        
        // Technicians are strictly allowed to unlock only during their active shift hours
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

    /**
     * Suspends a cabinet (bypass mode) — UC05: "Suspender Armário (Bypass)".
     *
     * <p>Used when a cabinet is stuck, damaged, or otherwise needs to be taken
     * out of normal operation by a supervisor/admin. Checks whether any tools
     * allocated to the cabinet are currently checked out (IN_USE): if so, the
     * cabinet is still suspended, but the response flags that pending tools
     * require manual reconciliation. Alerts and heartbeat-based offline
     * detection are silenced for a suspended cabinet (see HeartbeatService).
     *
     * @param id      the cabinet ID
     * @param actor   the username of the supervisor/admin initiating the suspension
     * @param request the HTTP request context for audit logging
     * @return a DTO describing the outcome, including any pending tools
     * @throws EntityNotFoundException if the cabinet is not found
     * @throws IllegalStateException   if the cabinet is already suspended
     */
    @Transactional
    public CabinetSuspendResultDTO suspendCabinet(String id, String actor, HttpServletRequest request) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));

        if (cabinet.isSuspended()) {
            throw new IllegalStateException("Cabinet " + id + " is already suspended.");
        }

        List<Allocation> active = allocationRepository.findActiveAllocationsByCabinetId(id);
        List<MissingToolDTO> pendingTools = active.stream()
                .filter(a -> a.getTool().getStatus() == Tool.ToolStatus.IN_USE)
                .map(a -> new MissingToolDTO(
                        a.getTool().getId(),
                        a.getTool().getDescription(),
                        a.getTool().getStatus().name()
                ))
                .toList();
        boolean pendencies = !pendingTools.isEmpty();

        cabinet.setSuspended(true);
        cabinet.setSuspendedAt(LocalDateTime.now());
        cabinetRepository.save(cabinet);

        outboxService.append(new AdminActionEvent(
                "CABINET_SUSPENDED", "Cabinet", id,
                jsonPayloadSerializer.serialize(java.util.Map.of(
                        "pendencies", pendencies,
                        "pendingToolIds", pendingTools.stream().map(MissingToolDTO::toolId).toList()
                )),
                actor
        ));

        String message = pendencies
                ? "Cabinet " + id + " in bypass. WARNING: " + pendingTools.size() + " tool(s) pending manual reconciliation."
                : "Cabinet " + id + " in bypass. Alerts silenced.";

        auditService.log(actor, "SUSPEND_CABINET", "CABINET_" + id,
                pendencies ? "WARNING" : "SUCCESS", message, request);
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_SUSPENDED");

        return new CabinetSuspendResultDTO(id, true, pendencies, pendingTools, message);
    }

    /**
     * Resumes a cabinet from bypass mode, restoring normal monitoring and alerts.
     *
     * @param id      the cabinet ID
     * @param actor   the username of the supervisor/admin resuming the cabinet
     * @param request the HTTP request context for audit logging
     * @return a DTO confirming the cabinet is no longer suspended
     * @throws EntityNotFoundException if the cabinet is not found
     * @throws IllegalStateException   if the cabinet is not currently suspended
     */
    @Transactional
    public CabinetSuspendResultDTO resumeCabinet(String id, String actor, HttpServletRequest request) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));

        if (!cabinet.isSuspended()) {
            throw new IllegalStateException("Cabinet " + id + " is not suspended.");
        }

        cabinet.setSuspended(false);
        cabinet.setSuspendedAt(null);
        cabinetRepository.save(cabinet);

        outboxService.append(new AdminActionEvent(
                "CABINET_RESUMED", "Cabinet", id,
                jsonPayloadSerializer.serialize(java.util.Map.of("resumedBy", actor)), actor
        ));
        auditService.log(actor, "RESUME_CABINET", "CABINET_" + id, "SUCCESS",
                "Cabinet bypass lifted; normal monitoring and alerts restored.", request);
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_RESUMED");

        return new CabinetSuspendResultDTO(id, false, false, List.of(),
                "Cabinet " + id + " resumed. Normal monitoring restored.");
    }

    /**
     * Registers a heartbeat ping from the cabinet to indicate it is online.
     *
     * @param id the cabinet ID
     * @throws EntityNotFoundException if the cabinet is not found
     */
    @Transactional
    public void registerHeartbeat(String id) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
        cabinet.recordHeartbeat(LocalDateTime.now());
        cabinetRepository.save(cabinet);
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_HEARTBEAT");
    }

    /**
     * Generates a clearance report for a cabinet, checking if any allocated tools are missing.
     *
     * @param id          the cabinet ID
     * @param generatedBy the username generating the report
     * @param request     the HTTP request context for audit logging
     * @return a DTO containing the clearance report details
     * @throws EntityNotFoundException if the cabinet is not found
     */
    @Transactional
    public ClearanceReportDTO generateClearanceReport(String id, String generatedBy, HttpServletRequest request) {
        if (!cabinetRepository.existsById(id)) {
            throw new EntityNotFoundException("Cabinet not found with id: " + id);
        }

        List<Allocation> active = allocationRepository.findActiveAllocationsByCabinetId(id);

        // Identifies tools allocated to this cabinet that are currently not marked as IN_CABINET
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


    /**
     * Generates a facility-wide clearance report — a single release verdict that
     * aggregates the inventory state of every active cabinet.
     *
     * <p>The verdict is deterministic and conservative: the facility is cleared
     * ("aircraft may be released to service") only when zero allocated tools are
     * unaccounted for across all cabinets. A single missing/in-use tool blocks
     * clearance, reflecting the full tool-accountability required by EASA
     * Part-145 (145.A.48) and FOD-prevention guidance (NAS412, AS9100): an
     * aircraft may not be released while any tool used on it is unaccounted for.
     *
     * @param generatedBy the user requesting the report
     * @param request     the HTTP request, for audit context
     * @return the aggregated facility clearance report
     */
    @Transactional
    public FacilityClearanceReportDTO generateFacilityClearanceReport(String generatedBy, HttpServletRequest request) {
        List<Cabinet> cabinets = cabinetRepository.findAll().stream()
                .filter(c -> c.getDeletedAt() == null)
                .toList();

        List<CabinetClearanceDTO> cabinetReports = new java.util.ArrayList<>();
        int totalAllocated = 0;
        int totalMissing = 0;
        int cabinetsCleared = 0;

        for (Cabinet cab : cabinets) {
            List<Allocation> active = allocationRepository.findActiveAllocationsByCabinetId(cab.getId());

            List<MissingToolDTO> missing = active.stream()
                    .filter(a -> a.getTool().getStatus() != Tool.ToolStatus.IN_CABINET)
                    .map(a -> new MissingToolDTO(
                            a.getTool().getId(),
                            a.getTool().getDescription(),
                            a.getTool().getStatus().name()
                    ))
                    .toList();

            boolean cabinetCleared = missing.isEmpty();
            if (cabinetCleared) {
                cabinetsCleared++;
            }
            totalAllocated += active.size();
            totalMissing += missing.size();

            cabinetReports.add(new CabinetClearanceDTO(
                    cab.getId(),
                    cab.getLocation(),
                    cabinetCleared,
                    active.size(),
                    missing
            ));
        }

        boolean cleared = totalMissing == 0;

        // Persist an aggregate snapshot for the audit trail. The synthetic
        // "FACILITY" cabinetId keeps per-cabinet history queries unaffected.
        ClearanceReport report = ClearanceReport.create("FACILITY", generatedBy, cleared, totalAllocated, totalMissing);
        clearanceReportRepository.save(report);

        if (cleared) {
            auditService.log(generatedBy, "EMIT_FACILITY_CLEARANCE", "FACILITY", "SUCCESS",
                    "Facility cleared for release. " + totalAllocated + " tools accounted for across "
                            + cabinets.size() + " cabinet(s).", request);
        } else {
            auditService.log(generatedBy, "EMIT_FACILITY_CLEARANCE", "FACILITY", "FAILURE",
                    "Facility NOT cleared. " + totalMissing + " tool(s) unaccounted across "
                            + (cabinets.size() - cabinetsCleared) + " cabinet(s).", request);
        }

        return new FacilityClearanceReportDTO(
                report.getId(),
                report.getGeneratedAt(),
                generatedBy,
                cleared,
                cabinets.size(),
                cabinetsCleared,
                totalAllocated,
                totalMissing,
                cabinetReports
        );
    }

    /**
     * Records a cabinet open event when physical access is detected.
     *
     * @param id      the cabinet ID
     * @param event   the event details including employee ID
     * @param request the HTTP request context
     */
    @Transactional
    public void registerCabinetOpen(String id, CabinetOpenEventDTO event, HttpServletRequest request) {
        auditService.log(id, "CABINET_OPEN", "CABINET_" + id, "SUCCESS", "Opened by " + event.getEmployeeId(), request);
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_OPEN");
    }

    /**
     * Logs a successful cabinet close event after inventory synchronization is completed.
     *
     * @param id         the cabinet ID
     * @param employeeId the employee who closed the cabinet
     * @param request    the HTTP request context
     */
    @Transactional
    public void logCabinetCloseSuccess(String id, String employeeId, HttpServletRequest request) {
        auditService.log(id, "CABINET_CLOSE", "CABINET_" + id, "SUCCESS", "Closed by " + employeeId + ". Inventory updated via CQRS.", request);
        messagingTemplate.convertAndSend("/topic/updates", "CABINET_CLOSE");
    }

    /**
     * Logs a failure event if closing the cabinet or synchronizing its inventory fails.
     *
     * @param id      the cabinet ID
     * @param message the failure reason
     * @param request the HTTP request context
     */
    @Transactional
    public void logCabinetCloseFailure(String id, String message, HttpServletRequest request) {
        auditService.log(id, "CABINET_CLOSE_ATTEMPT", "CABINET_" + id, "FAILURE", message, request);
    }
}
