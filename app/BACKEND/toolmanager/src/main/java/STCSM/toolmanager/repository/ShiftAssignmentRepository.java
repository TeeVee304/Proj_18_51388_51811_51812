package STCSM.toolmanager.repository;
import STCSM.toolmanager.model.ShiftAssignment;
import STCSM.toolmanager.model.ShiftAssignmentID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ShiftAssignmentRepository extends JpaRepository<ShiftAssignment, ShiftAssignmentID> {}
