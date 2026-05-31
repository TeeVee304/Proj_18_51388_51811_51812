package STCSM.toolmanager.repository;
import STCSM.toolmanager.model.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
/**
 * Repository interface for managing {@link Shift} entities.
 */
public interface ShiftRepository extends JpaRepository<Shift, Integer> {}
