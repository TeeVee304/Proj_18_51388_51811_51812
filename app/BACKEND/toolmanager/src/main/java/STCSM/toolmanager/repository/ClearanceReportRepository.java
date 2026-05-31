package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ClearanceReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for managing {@link ClearanceReport} entities.
 */
@Repository
public interface ClearanceReportRepository extends JpaRepository<ClearanceReport, String> {
    
    /**
     * Finds clearance reports by cabinet ID, ordered by generation date descending.
     *
     * @param cabinetId The ID of the cabinet.
     * @return A list of clearance reports.
     */
    List<ClearanceReport> findByCabinetIdOrderByGeneratedAtDesc(String cabinetId);
}
