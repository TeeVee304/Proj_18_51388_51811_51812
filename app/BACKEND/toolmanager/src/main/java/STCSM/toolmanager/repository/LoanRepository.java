package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, LoanID> {

    @Query("SELECT l FROM Loan l WHERE l.id.toolId = :toolId AND l.returnDate IS NULL")
    Optional<Loan> findOpenLoanByToolId(@Param("toolId") String toolId);

    @Query("SELECT l FROM Loan l WHERE l.id.collaboratorId = :collaboratorId AND l.returnDate IS NULL")
    List<Loan> findOpenLoansByCollaboratorId(@Param("collaboratorId") String collaboratorId);

    @Query("SELECT l FROM Loan l WHERE l.returnDate IS NULL")
    List<Loan> findAllOpenLoans();
}
