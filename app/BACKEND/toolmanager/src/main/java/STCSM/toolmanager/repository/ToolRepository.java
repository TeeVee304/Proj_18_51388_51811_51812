package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Tool;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ToolRepository extends JpaRepository<Tool, String> {}
