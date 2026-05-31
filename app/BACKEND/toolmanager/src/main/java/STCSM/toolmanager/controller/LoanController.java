package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.service.LoanService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller for managing tool loans.
 */
@RestController
@RequestMapping("/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    /**
     * Gets all loans.
     * @return List of all loans.
     */
    @GetMapping
    public List<Loan> getAll() { return loanService.getAll(); }

    /**
     * Gets open loans that have not been returned.
     * @return List of open loans.
     */
    @GetMapping("/open")
    public List<Loan> getOpenLoans() { return loanService.getOpenLoans(); }
}
