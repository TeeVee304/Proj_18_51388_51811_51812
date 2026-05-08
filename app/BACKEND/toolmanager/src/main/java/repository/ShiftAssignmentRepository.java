package repository;
import model.ShiftAssignment;
import model.ShiftAssignmentID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ShiftAssignmentRepository extends JpaRepository<ShiftAssignment, ShiftAssignmentID> {}