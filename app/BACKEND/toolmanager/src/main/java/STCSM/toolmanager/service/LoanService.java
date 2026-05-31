package STCSM.toolmanager.service;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** Service for managing tool loans. */
@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;

    /** Retrieves all loans. */
    public List<Loan> getAll() {
        return loanRepository.findAll();
    }

    /** Retrieves all open loans. */
    public List<Loan> getOpenLoans() {
        return loanRepository.findAllOpenLoans();
    }
}
