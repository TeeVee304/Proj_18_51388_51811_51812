package STCSM.toolmanager.repository;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanId;
import org.springframework.data.jpa.repository.JpaRepository;
public interface LoanRepository extends JpaRepository<Loan, LoanId> {}