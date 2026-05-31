package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.Shift;
import STCSM.toolmanager.repository.ShiftRepository;
import STCSM.toolmanager.infrastructure.JsonPayloadSerializer;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Service for managing shifts. */
@Service
@RequiredArgsConstructor
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final JsonPayloadSerializer jsonPayloadSerializer;

    /** Retrieves all shifts. */
    public List<Shift> getAll() {
        return shiftRepository.findAll();
    }

    /** Creates a new shift. */
    @Transactional
    public Shift create(Shift shift) {
        Shift saved = shiftRepository.save(shift);
        eventPublisher.publishEvent(new AdminActionEvent(
                "SHIFT_CREATED", "Shift", String.valueOf(saved.getId()),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        return saved;
    }

    /** Physically deletes a shift by ID. */
    @Transactional
    public void delete(Integer id) {
        Shift shift = shiftRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Shift not found with id: " + id));
        eventPublisher.publishEvent(new AdminActionEvent(
                "SHIFT_DELETED", "Shift", String.valueOf(id),
                jsonPayloadSerializer.serialize(shift), "system"
        ));
        shiftRepository.deleteById(id);
    }
}
