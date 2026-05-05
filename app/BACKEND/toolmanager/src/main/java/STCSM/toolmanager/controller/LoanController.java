package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.LoanRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/loans")
public class LoanController {

    private final LoanRepository loanRepository;

    public LoanController(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    /** GET /loans — todos os empréstimos */
    @GetMapping
    public List<Loan> getAll() { return loanRepository.findAll(); }

    /** GET /loans/open — apenas empréstimos sem returnDate (ferramenta ainda em uso) */
    @GetMapping("/open")
    public List<Loan> getOpenLoans() { return loanRepository.findAllOpenLoans(); }
}