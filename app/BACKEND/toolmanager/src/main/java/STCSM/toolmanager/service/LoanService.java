package STCSM.toolmanager.service;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service encapsulating business rules for tool loans.
 * Provides read-only operations for tracking loan history and current open loans.
 */
@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;

    /**
     * Retrieves all loan records, including past and active ones.
     *
     * @return a list of all loans
     */
    public List<Loan> getAll() {
        return loanRepository.findAll();
    }

    /**
     * Retrieves only currently active open loans.
     *
     * @return a list of open loans
     */
    public List<Loan> getOpenLoans() {
        return loanRepository.findAllOpenLoans();
    }
}
