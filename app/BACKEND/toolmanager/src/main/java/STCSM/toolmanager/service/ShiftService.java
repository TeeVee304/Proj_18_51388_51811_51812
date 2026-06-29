package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.Shift;
import STCSM.toolmanager.repository.ShiftRepository;
import STCSM.toolmanager.model.ShiftSchedule;
import STCSM.toolmanager.repository.ShiftScheduleRepository;
import STCSM.toolmanager.infrastructure.JsonPayloadSerializer;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Service encapsulating business rules for shifts.
 * Manages the creation, deletion, and validation of employee shifts.
 */
@Service
@RequiredArgsConstructor
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final ShiftScheduleRepository shiftScheduleRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final OutboxService outboxService;
    private final JsonPayloadSerializer jsonPayloadSerializer;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    private static final int TOLERANCE_MINUTES = 15;

    /**
     * Retrieves all configured shifts.
     *
     * @return a list of all shifts
     */
    public List<Shift> getAll() {
        return shiftRepository.findAll();
    }

    /**
     * Creates a new shift.
     *
     * @param shift the shift entity to create
     * @return the saved shift
     */
    @Transactional
    public Shift create(Shift shift) {
        Shift saved = shiftRepository.save(shift);
        outboxService.append(new AdminActionEvent(
                "SHIFT_CREATED", "Shift", String.valueOf(saved.getId()),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "SHIFT_CREATED");
        return saved;
    }

    /**
     * Deletes a shift by its ID.
     *
     * @param id the shift ID
     * @throws EntityNotFoundException if the shift is not found
     */
    @Transactional
    public void delete(Integer id) {
        Shift shift = shiftRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Shift not found with id: " + id));
        outboxService.append(new AdminActionEvent(
                "SHIFT_DELETED", "Shift", String.valueOf(id),
                jsonPayloadSerializer.serialize(shift), "system"
        ));
        shiftRepository.deleteById(id);
        messagingTemplate.convertAndSend("/topic/updates", "SHIFT_DELETED");
    }

    /**
     * Verifies if an employee is currently in an active shift, accounting for a tolerance window.
     *
     * @param employeeId the employee ID
     * @param now        the current time to check against
     * @return true if the employee is in an active shift, false otherwise
     */
    @Transactional(readOnly = true)
    public boolean isEmployeeInActiveShift(String employeeId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        LocalTime currentTime = now.toLocalTime();

        List<ShiftSchedule> todayShifts = shiftScheduleRepository.findShiftsForEmployeeOnDate(employeeId, today);

        if (todayShifts == null || todayShifts.isEmpty()) {
            return false;
        }

        for (ShiftSchedule schedule : todayShifts) {
            LocalTime startTime = schedule.getShift().getStartTime();
            LocalTime endTime = schedule.getShift().getEndTime();

            // Calculate tolerant start and end times
            LocalTime tolerantStartTime = startTime.minusMinutes(TOLERANCE_MINUTES);
            LocalTime tolerantEndTime = endTime.plusMinutes(TOLERANCE_MINUTES);

            boolean isNightShift = endTime.isBefore(startTime); 
            
            if (isNightShift) {
                // Night shift spans across midnight
                if (currentTime.isAfter(tolerantStartTime) || currentTime.isBefore(tolerantEndTime)) {
                    return true;
                }
            } else {
                if (!currentTime.isBefore(tolerantStartTime) && !currentTime.isAfter(tolerantEndTime)) {
                    return true;
                }
            }
        }

        return false;
    }
}
