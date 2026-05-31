package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Tool;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository interface for managing {@link Tool} entities.
 */
public interface ToolRepository extends JpaRepository<Tool, String> {}
