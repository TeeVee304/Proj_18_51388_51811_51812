package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ShiftSchedule;
import STCSM.toolmanager.model.ShiftScheduleID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository interface for managing ShiftSchedule entities.
 */
public interface ShiftScheduleRepository extends JpaRepository<ShiftSchedule, ShiftScheduleID> {

    /**
     * Finds shift schedules for a specific employee on a given date.
     *
     * @param employeeId Identifier of the employee
     * @param assignmentDate Date of the shift assignment
     * @return List of matching shift schedules
     */
    List<ShiftSchedule> findByIdEmployeeIdAndIdAssignmentDate(String employeeId, LocalDate assignmentDate);

    /**
     * Retrieves detailed shift information for an employee on a specific date.
     *
     * @param employeeId Identifier of the employee
     * @param assignmentDate Date of the shift assignment
     * @return List of shift schedules with joined shift details
     */
    @Query("SELECT s FROM ShiftSchedule s JOIN s.shift sh WHERE s.id.employeeId = :employeeId AND s.id.assignmentDate = :assignmentDate")
    List<ShiftSchedule> findShiftsForEmployeeOnDate(@Param("employeeId") String employeeId, @Param("assignmentDate") LocalDate assignmentDate);

}
