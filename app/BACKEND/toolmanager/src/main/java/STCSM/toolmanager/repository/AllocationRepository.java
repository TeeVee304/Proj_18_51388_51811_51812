package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface AllocationRepository extends JpaRepository<Allocation, AllocationID> {

    @Query("SELECT a FROM Allocation a WHERE a.id.cabinetId = :cabinetId AND a.exitDate IS NULL")
    List<Allocation> findActiveAllocationsByCabinetId(@Param("cabinetId") String cabinetId);

    @Query("SELECT a FROM Allocation a WHERE a.id.toolId = :toolId AND a.exitDate IS NULL")
    Optional<Allocation> findActiveAllocationByToolId(@Param("toolId") String toolId);
}
