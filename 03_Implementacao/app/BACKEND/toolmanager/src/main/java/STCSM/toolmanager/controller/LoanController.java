package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.LoanHistoryDTO;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.service.LoanService;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * REST Controller for managing Loan entities.
 * Exposes endpoints for retrieving loans.
 */
@RestController
@RequestMapping("/loans")
public class LoanController {

    private final LoanService loanService;

    /**
     * Constructs a new LoanController.
     *
     * @param loanService the service handling loan operations
     */
    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    
    /**
     * Retrieves all loans.
     *
     * @return a list of all loans
     */
    @GetMapping
    public List<LoanHistoryDTO> getAll() { return loanService.getAll(); }

    
    /**
     * Retrieves all currently open loans.
     *
     * @return a list of open loans
     */
    @GetMapping("/open")
    public List<Loan> getOpenLoans() { return loanService.getOpenLoans(); }
}
