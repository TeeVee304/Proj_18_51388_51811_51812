package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing tool loans.
 */
public interface LoanRepository extends JpaRepository<Loan, LoanID> {

    /**
     * Finds an active loan for a specific tool.
     *
     * @param toolId Identifier of the tool
     * @return Optional containing the loan if open
     */
    @Query("SELECT l FROM Loan l WHERE l.id.toolId = :toolId AND l.returnDate IS NULL")
    Optional<Loan> findOpenLoanByToolId(@Param("toolId") String toolId);

    /**
     * Finds all active loans for a specific employee.
     *
     * @param employeeId Identifier of the employee
     * @return List of open loans
     */
    @Query("SELECT l FROM Loan l WHERE l.id.employeeId = :employeeId AND l.returnDate IS NULL")
    List<Loan> findOpenLoansByEmployeeId(@Param("employeeId") String employeeId);

    /**
     * Finds all currently active loans in the system.
     *
     * @return List of all open loans
     */
    @Query("SELECT l FROM Loan l WHERE l.returnDate IS NULL")
    List<Loan> findAllOpenLoans();
}
