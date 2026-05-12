package STCSM.toolmanager.service;

import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;

    public List<Loan> getAll() {
        return loanRepository.findAll();
    }

    public List<Loan> getOpenLoans() {
        return loanRepository.findAllOpenLoans();
    }
}
