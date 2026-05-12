package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.Shift;
import STCSM.toolmanager.repository.ShiftRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final ApplicationEventPublisher eventPublisher;

    public List<Shift> getAll() {
        return shiftRepository.findAll();
    }

    @Transactional
    public Shift create(Shift shift) {
        Shift saved = shiftRepository.save(shift);
        eventPublisher.publishEvent(new AdminActionEvent(
                "SHIFT_CREATED", "Shift", String.valueOf(saved.getId()),
                toPayload(saved), "system"
        ));
        return saved;
    }

    /**
     * Turno não possui referências históricas (FK) nas tabelas operacionais,
     * pelo que a eliminação física é segura. A ação é auditada antes da remoção.
     */
    @Transactional
    public void delete(Integer id) {
        Shift shift = shiftRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Shift not found with id: " + id));
        eventPublisher.publishEvent(new AdminActionEvent(
                "SHIFT_DELETED", "Shift", String.valueOf(id),
                toPayload(shift), "system"
        ));
        shiftRepository.deleteById(id);
    }

    // --- Helpers ---

    private String toPayload(Shift s) {
        return String.format(
                "{\"id\":%d,\"designation\":\"%s\",\"startTime\":\"%s\",\"endTime\":\"%s\"}",
                s.getId(), s.getDesignation(), s.getStartTime(), s.getEndTime()
        );
    }
}
