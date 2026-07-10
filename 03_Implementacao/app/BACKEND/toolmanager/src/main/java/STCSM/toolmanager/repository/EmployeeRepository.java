package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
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

    List<Employee> findByDeletedAtIsNull();

    @Query(value = "SELECT * FROM employee WHERE id = :id", nativeQuery = true)
    Optional<Employee> findByIdIncludingDeleted(@Param("id") String id);

    @Query(value = "SELECT * FROM employee WHERE username = :username", nativeQuery = true)
    Optional<Employee> findByUsernameIncludingDeleted(@Param("username") String username);
}
