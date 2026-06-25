package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Repository interface for managing {@link Employee} entities.
 */
public interface EmployeeRepository extends JpaRepository<Employee, String> {
    
    /**
     * Finds an employee by their username.
     *
     * @param username The username of the employee.
     * @return The employee, if found.
     */
    Optional<Employee> findByUsername(String username);

    /**
     * Checks whether an employee with the given username already exists.
     *
     * @param username The username to check.
     * @return True if a record exists.
     */
    boolean existsByUsername(String username);
}
