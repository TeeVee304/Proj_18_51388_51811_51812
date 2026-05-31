package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing {@link Allocation} entities.
 */
public interface AllocationRepository extends JpaRepository<Allocation, AllocationID> {

    /**
     * Finds active allocations for a given cabinet.
     *
     * @param cabinetId The ID of the cabinet.
     * @return A list of active allocations for the cabinet.
     */
    @Query("SELECT a FROM Allocation a WHERE a.id.cabinetId = :cabinetId AND a.exitDate IS NULL")
    List<Allocation> findActiveAllocationsByCabinetId(@Param("cabinetId") String cabinetId);

    /**
     * Finds the active allocation for a given tool.
     *
     * @param toolId The ID of the tool.
     * @return The active allocation for the tool, if present.
     */
    @Query("SELECT a FROM Allocation a WHERE a.id.toolId = :toolId AND a.exitDate IS NULL")
    Optional<Allocation> findActiveAllocationByToolId(@Param("toolId") String toolId);
}
