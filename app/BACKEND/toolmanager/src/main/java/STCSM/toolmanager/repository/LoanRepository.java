package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing {@link Loan} entities.
 */
public interface LoanRepository extends JpaRepository<Loan, LoanID> {

    /**
     * Finds an open loan for a specific tool.
     *
     * @param toolId The ID of the tool.
     * @return The open loan for the tool, if present.
     */
    @Query("SELECT l FROM Loan l WHERE l.id.toolId = :toolId AND l.returnDate IS NULL")
    Optional<Loan> findOpenLoanByToolId(@Param("toolId") String toolId);

    /**
     * Finds all open loans for a specific employee.
     *
     * @param employeeId The ID of the employee.
     * @return A list of open loans for the employee.
     */
    @Query("SELECT l FROM Loan l WHERE l.id.employeeId = :employeeId AND l.returnDate IS NULL")
    List<Loan> findOpenLoansByEmployeeId(@Param("employeeId") String employeeId);

    /**
     * Finds all currently open loans.
     *
     * @return A list of all open loans.
     */
    @Query("SELECT l FROM Loan l WHERE l.returnDate IS NULL")
    List<Loan> findAllOpenLoans();
}
