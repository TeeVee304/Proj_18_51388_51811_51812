package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ClearanceReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClearanceReportRepository extends JpaRepository<ClearanceReport, String> {
    List<ClearanceReport> findByCabinetIdOrderByGeneratedAtDesc(String cabinetId);
}
