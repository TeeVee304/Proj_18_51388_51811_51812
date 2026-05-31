package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.dto.*;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.LoanRepository;
import STCSM.toolmanager.infrastructure.JsonPayloadSerializer;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private final JsonPayloadSerializer jsonPayloadSerializer;
    private final PasswordEncoder passwordEncoder;

    public List<Employee> getAll() {
        return employeeRepository.findAll();
    }

    public Employee getById(String id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
    }

    public boolean exists(String id) {
        return employeeRepository.existsById(id);
    }

    @Transactional
    public Employee create(CreateEmployeeRequest req) {
        Employee employee = new Employee();
        employee.setId(req.id());
        employee.setFirstName(req.firstName());
        employee.setLastName(req.lastName());
        employee.setUsername(req.username());
        employee.setPassword(passwordEncoder.encode(req.password()));
        employee.setRole(req.role());
        employee.setSuspended(req.suspended());

        Employee saved = employeeRepository.save(employee);
        eventPublisher.publishEvent(new AdminActionEvent(
                "EMPLOYEE_CREATED", "Employee", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        return saved;
    }

    @Transactional
    public Employee update(String id, UpdateEmployeeRequest req) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
        
        employee.setFirstName(req.firstName());
        employee.setLastName(req.lastName());
        employee.setUsername(req.username());
        if (req.password() != null && !req.password().isBlank()) {
            employee.setPassword(passwordEncoder.encode(req.password()));
        }
        employee.setRole(req.role());
        employee.setSuspended(req.suspended());

        Employee saved = employeeRepository.save(employee);
        eventPublisher.publishEvent(new AdminActionEvent(
                "EMPLOYEE_UPDATED", "Employee", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        return saved;
    }

    @Transactional
    public void delete(String id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
        employee.setDeletedAt(LocalDateTime.now());
        employeeRepository.save(employee);
        eventPublisher.publishEvent(new AdminActionEvent(
                "EMPLOYEE_DELETED", "Employee", id,
                jsonPayloadSerializer.serialize(employee), "system"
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
}
