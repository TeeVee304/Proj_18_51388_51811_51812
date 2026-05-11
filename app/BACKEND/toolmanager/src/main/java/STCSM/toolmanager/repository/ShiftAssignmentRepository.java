package stcsm.repository;
import stcsm.model.ShiftAssignment;
import stcsm.model.ShiftAssignmentID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ShiftAssignmentRepository extends JpaRepository<ShiftAssignment, ShiftAssignmentID> {}