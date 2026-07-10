package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ClearanceReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for managing ClearanceReport entities.
 */
@Repository
public interface ClearanceReportRepository extends JpaRepository<ClearanceReport, String> {
    
    /**
     * Finds all clearance reports for a specific cabinet, ordered by generation date descending.
     *
     * @param cabinetId Target cabinet identifier
     * @return List of clearance reports
     */
    List<ClearanceReport> findByCabinetIdOrderByGeneratedAtDesc(String cabinetId);
}
