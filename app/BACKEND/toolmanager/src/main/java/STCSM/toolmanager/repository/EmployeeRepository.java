package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Repository interface for managing Employee entities.
 */
public interface EmployeeRepository extends JpaRepository<Employee, String> {
    
    /**
     * Finds an employee by their username.
     *
     * @param username Exact login username
     * @return Optional containing the employee if found
     */
    Optional<Employee> findByUsername(String username);

    /**
     * Checks if an employee with the given username exists.
     *
     * @param username Username to check
     * @return True if the username exists, false otherwise
     */
    boolean existsByUsername(String username);
}
