package STCSM.toolmanager.service;

import STCSM.toolmanager.client.CabinetHardwareClient;
import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.dto.ClearanceReportDTO;
import STCSM.toolmanager.dto.CabinetLockResultDTO;
import STCSM.toolmanager.dto.MissingToolDTO;
import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.ClearanceReport;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.ClearanceReportRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CabinetService {

    private static final Logger log = LoggerFactory.getLogger(CabinetService.class);

    private final CabinetRepository cabinetRepository;
    private final CabinetHardwareClient hardwareClient;
    private final AllocationRepository allocationRepository;
    private final ClearanceReportRepository clearanceReportRepository;
    private final ApplicationEventPublisher eventPublisher;

    public List<Cabinet> getAll() {
        return cabinetRepository.findAll();
    }

    public Cabinet getById(String id) {
        return cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
    }

    @Transactional
    public Cabinet create(Cabinet cabinet) {
        Cabinet saved = cabinetRepository.save(cabinet);
        eventPublisher.publishEvent(new AdminActionEvent(
                "CABINET_CREATED", "Cabinet", saved.getId(),
                toPayload(saved), "system"
        ));
        return saved;
    }

    @Transactional
    public Cabinet update(String id, Cabinet updated) {
        if (!cabinetRepository.existsById(id)) {
            throw new EntityNotFoundException("Cabinet not found with id: " + id);
        }
        updated.setId(id);
        Cabinet saved = cabinetRepository.save(updated);
        eventPublisher.publishEvent(new AdminActionEvent(
                "CABINET_UPDATED", "Cabinet", saved.getId(),
                toPayload(saved), "system"
        ));
        return saved;
    }

    /**
     * Soft delete: marca o armário como eliminado sem remover o registo da base de dados.
     * Preserva a integridade referencial de alocações e empréstimos históricos.
     */
    @Transactional
    public void delete(String id) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
        cabinet.setDeletedAt(LocalDateTime.now());
        cabinetRepository.save(cabinet);
        eventPublisher.publishEvent(new AdminActionEvent(
                "CABINET_DELETED", "Cabinet", id,
                toPayload(cabinet), "system"
        ));
    }

    @Transactional
    public CabinetLockResultDTO lockCabinet(String id) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));

        cabinet.markOffline();
        cabinetRepository.save(cabinet);

        String lockResult = hardwareClient.sendLockCommand(cabinet.getIpAddress(), id);
        return new CabinetLockResultDTO(cabinet, lockResult);
    }

    @Transactional
    public void registerHeartbeat(String id) {
        Cabinet cabinet = cabinetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
        cabinet.recordHeartbeat(LocalDateTime.now());
        cabinetRepository.save(cabinet);
    }

    @Transactional
    public ClearanceReportDTO generateClearanceReport(String id, String generatedBy) {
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

    // --- Helpers ---

    private String toPayload(Cabinet c) {
        return String.format(
                "{\"id\":\"%s\",\"location\":\"%s\",\"macAddress\":\"%s\",\"capacity\":%d,\"networkStatus\":\"%s\"}",
                c.getId(), c.getLocation(), c.getMacAddress(), c.getCapacity(), c.getNetworkStatus()
        );
    }
}
