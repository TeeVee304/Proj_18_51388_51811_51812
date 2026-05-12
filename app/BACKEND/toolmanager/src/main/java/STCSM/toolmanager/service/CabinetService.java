package STCSM.toolmanager.service;

import STCSM.toolmanager.client.CabinetHardwareClient;
import STCSM.toolmanager.dto.CabinetLockResultDTO;
import STCSM.toolmanager.dto.ClearanceReportDTO;
import STCSM.toolmanager.dto.MissingToolDTO;
import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CabinetService {

    private static final Logger log = LoggerFactory.getLogger(CabinetService.class);

    private final CabinetRepository cabinetRepo;
    private final CabinetHardwareClient hardwareClient;
    private final AllocationRepository allocationRepo;

    public List<Cabinet> getAll() {
        return cabinetRepo.findAll();
    }

    public Cabinet getById(String id) {
        return cabinetRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
    }

    @Transactional
    public Cabinet create(Cabinet cabinet) {
        return cabinetRepo.save(cabinet);
    }

    @Transactional
    public Cabinet update(String id, Cabinet updated) {
        if (!cabinetRepo.existsById(id)) {
            throw new EntityNotFoundException("Cabinet not found with id: " + id);
        }
        updated.setId(id);
        return cabinetRepo.save(updated);
    }

    @Transactional
    public void delete(String id) {
        if (!cabinetRepo.existsById(id)) {
            throw new EntityNotFoundException("Cabinet not found with id: " + id);
        }
        cabinetRepo.deleteById(id);
    }

    @Transactional
    public CabinetLockResultDTO lockCabinet(String id) {
        Cabinet cabinet = cabinetRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));

        cabinet.markOffline();
        cabinetRepo.save(cabinet);

        String lockResult = hardwareClient.sendLockCommand(cabinet.getIpAddress(), id);
        return new CabinetLockResultDTO(cabinet, lockResult);
    }

    @Transactional
    public void registerHeartbeat(String id) {
        Cabinet cabinet = cabinetRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found with id: " + id));
        cabinet.recordHeartbeat(LocalDateTime.now());
        cabinetRepo.save(cabinet);
    }

    public ClearanceReportDTO generateClearanceReport(String id) {
        if (!cabinetRepo.existsById(id)) {
            throw new EntityNotFoundException("Cabinet not found with id: " + id);
        }

        List<Allocation> active = allocationRepo.findActiveAllocationsByCabinetId(id);

        List<MissingToolDTO> missing = active.stream()
                .filter(a -> a.getTool().getCurrentStatus() != Tool.ToolStatus.IN_CABINET)
                .map(a -> new MissingToolDTO(
                        a.getTool().getId(),
                        a.getTool().getDescription(),
                        a.getTool().getCurrentStatus().name()
                ))
                .toList();

        return new ClearanceReportDTO(id, missing.isEmpty(), active.size(), missing);
    }
}
