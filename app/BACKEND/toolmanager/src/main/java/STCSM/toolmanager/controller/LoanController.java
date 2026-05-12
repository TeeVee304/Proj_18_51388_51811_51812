package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.service.LoanService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    /** GET /loans — todos os empréstimos */
    @GetMapping
    public List<Loan> getAll() { return loanService.getAll(); }

    /** GET /loans/open — apenas empréstimos sem returnDate (ferramenta ainda em uso) */
    @GetMapping("/open")
    public List<Loan> getOpenLoans() { return loanService.getOpenLoans(); }
}
