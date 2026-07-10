package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Tool;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Repository interface for managing Tool entities.
 */
public interface ToolRepository extends JpaRepository<Tool, String> {

    @Query(value = "SELECT * FROM tool", nativeQuery = true)
    List<Tool> findAllIncludingDeleted();
}
