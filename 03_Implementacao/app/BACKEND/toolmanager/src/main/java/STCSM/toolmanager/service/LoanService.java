package STCSM.toolmanager.service;

import STCSM.toolmanager.dto.LoanHistoryDTO;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.LoanRepository;
import STCSM.toolmanager.repository.ToolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Service encapsulating business rules for tool loans.
 * Provides read-only operations for tracking loan history and current open loans.
 */
@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;
    private final EmployeeRepository employeeRepository;
    private final ToolRepository toolRepository;

    /**
     * Retrieves all loan records, including past and active ones, resolving the
     * associated tool and employee even when they have been soft-deleted, so that
     * removed staff still appear in the operation history.
     *
     * @return a list of loan history entries
     */
    @Transactional(readOnly = true)
    public List<LoanHistoryDTO> getAll() {
        Map<String, Employee> employees = employeeRepository.findAll().stream()
                .collect(Collectors.toMap(Employee::getId, Function.identity(), (a, b) -> a));
        Map<String, Tool> tools = toolRepository.findAllIncludingDeleted().stream()
                .collect(Collectors.toMap(Tool::getId, Function.identity(), (a, b) -> a));

        return loanRepository.findAll().stream().map(l -> {
            String toolId = l.getId().getToolId();
            String employeeId = l.getId().getEmployeeId();
            Tool tool = tools.get(toolId);
            Employee employee = employees.get(employeeId);
            return new LoanHistoryDTO(
                    new LoanHistoryDTO.LoanKey(toolId, employeeId, l.getId().getWithdrawalDate()),
                    tool != null ? new LoanHistoryDTO.ToolRef(tool.getId(), tool.getDescription()) : null,
                    employee != null
                            ? new LoanHistoryDTO.EmployeeRef(employee.getId(), employee.getFirstName(),
                                    employee.getLastName(), employee.getDeletedAt())
                            : null,
                    l.getReturnDate());
        }).toList();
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
