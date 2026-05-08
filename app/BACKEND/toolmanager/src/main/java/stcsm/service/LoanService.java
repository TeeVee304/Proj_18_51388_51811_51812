package stcsm.service;

import stcsm.model.Loan;
import stcsm.repository.LoanRepository;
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
