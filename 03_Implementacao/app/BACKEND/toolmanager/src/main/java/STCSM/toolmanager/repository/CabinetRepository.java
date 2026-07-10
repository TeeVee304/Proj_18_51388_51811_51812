package STCSM.toolmanager.repository;
import STCSM.toolmanager.model.Cabinet;
import org.springframework.data.jpa.repository.JpaRepository;
/**
 * Repository interface for managing Cabinet entities.
 */
public interface CabinetRepository extends JpaRepository<Cabinet, String> {}
