package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.dto.EmployeeClearanceDTO;
import STCSM.toolmanager.dto.PendingReturnDTO;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.LoanRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final LoanRepository loanRepository;
    private final ApplicationEventPublisher eventPublisher;

    public List<Employee> getAll() {
        return employeeRepository.findAll();
    }

    public Employee getById(String id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
    }

    @Transactional
    public Employee create(Employee employee) {
        Employee saved = employeeRepository.save(employee);
        eventPublisher.publishEvent(new AdminActionEvent(
                "EMPLOYEE_CREATED", "Employee", saved.getId(),
                toPayload(saved), "system"
        ));
        return saved;
    }

    @Transactional
    public Employee update(String id, Employee updated) {
        if (!employeeRepository.existsById(id)) {
            throw new EntityNotFoundException("Employee not found with id: " + id);
        }
        updated.setId(id);
        Employee saved = employeeRepository.save(updated);
        eventPublisher.publishEvent(new AdminActionEvent(
                "EMPLOYEE_UPDATED", "Employee", saved.getId(),
                toPayload(saved), "system"
        ));
        return saved;
    }

    /**
     * Soft delete: marca o empregado como eliminado sem remover o registo.
     * Preserva a integridade referencial de empréstimos históricos (Loan).
     */
    @Transactional
    public void delete(String id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
        employee.setDeletedAt(LocalDateTime.now());
        employeeRepository.save(employee);
        eventPublisher.publishEvent(new AdminActionEvent(
                "EMPLOYEE_DELETED", "Employee", id,
                toPayload(employee), "system"
        ));
    }

    public EmployeeClearanceDTO checkExitClearance(String id) {
        if (!employeeRepository.existsById(id)) {
            throw new EntityNotFoundException("Employee not found with id: " + id);
        }

        List<Loan> openLoans = loanRepository.findOpenLoansByEmployeeId(id);

        List<PendingReturnDTO> pending = openLoans.stream()
                .map(l -> new PendingReturnDTO(
                        l.getTool().getId(),
                        l.getTool().getDescription(),
                        l.getId().getWithdrawalDate().toString()
                ))
                .toList();

        return new EmployeeClearanceDTO(id, pending.isEmpty(), pending);
    }

    // --- Helpers ---

    private String toPayload(Employee c) {
        return String.format(
                "{\"id\":\"%s\",\"firstName\":\"%s\",\"lastName\":\"%s\",\"role\":\"%s\",\"suspended\":%b}",
                c.getId(), c.getFirstName(), c.getLastName(), c.getRole(), c.getSuspended()
        );
    }
}
