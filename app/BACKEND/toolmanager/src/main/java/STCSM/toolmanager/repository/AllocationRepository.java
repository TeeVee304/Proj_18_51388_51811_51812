package STCSM.toolmanager.repository;
import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationId;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AllocationRepository extends JpaRepository<Allocation, AllocationId> {}