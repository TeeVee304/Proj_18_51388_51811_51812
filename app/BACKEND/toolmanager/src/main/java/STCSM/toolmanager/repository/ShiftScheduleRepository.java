package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ShiftSchedule;
import STCSM.toolmanager.model.ShiftScheduleID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ShiftScheduleRepository extends JpaRepository<ShiftSchedule, ShiftScheduleID> {

    List<ShiftSchedule> findByIdEmployeeIdAndIdAssignmentDate(String employeeId, LocalDate assignmentDate);

    @Query("SELECT s FROM ShiftSchedule s JOIN s.shift sh WHERE s.id.employeeId = :employeeId AND s.id.assignmentDate = :assignmentDate")
    List<ShiftSchedule> findShiftsForEmployeeOnDate(@Param("employeeId") String employeeId, @Param("assignmentDate") LocalDate assignmentDate);

}
