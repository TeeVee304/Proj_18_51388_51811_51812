package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing tool allocations.
 */
public interface AllocationRepository extends JpaRepository<Allocation, AllocationID> {

    /**
     * Finds all active (non-terminated) allocations for a given cabinet.
     *
     * @param cabinetId Identifier of the cabinet
     * @return List of active allocations
     */
    @Query("SELECT a FROM Allocation a WHERE a.id.cabinetId = :cabinetId AND a.exitDate IS NULL")
    List<Allocation> findActiveAllocationsByCabinetId(@Param("cabinetId") String cabinetId);

    /**
     * Finds the active allocation for a specific tool, if it exists.
     *
     * @param toolId Identifier of the tool
     * @return Optional containing the allocation if active
     */
    @Query("SELECT a FROM Allocation a WHERE a.id.toolId = :toolId AND a.exitDate IS NULL")
    Optional<Allocation> findActiveAllocationByToolId(@Param("toolId") String toolId);
}
