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

/** Service for managing employees. */
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final LoanRepository loanRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final OutboxService outboxService;
    private final JsonPayloadSerializer jsonPayloadSerializer;
    private final PasswordEncoder passwordEncoder;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    /** Retrieves all employees. */
    public List<Employee> getAll() {
        return employeeRepository.findAll();
    }

    /** Retrieves an employee by ID. */
    public Employee getById(String id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
    }

    /** Checks if an employee exists by ID. */
    public boolean exists(String id) {
        return employeeRepository.existsById(id);
    }

    /** Creates a new employee. */
    @Transactional
    public Employee create(CreateEmployeeRequest req) {
        Employee employee = new Employee();
        employee.setId(req.id());
        employee.setFirstName(req.firstName());
        employee.setLastName(req.lastName());
        
        String generatedUsername = req.firstName().trim().toLowerCase() + "." + req.lastName().trim().toLowerCase() + "@tap.pt";
        if (employeeRepository.existsByUsername(generatedUsername)) {
            throw new IllegalStateException(
                "Username '" + generatedUsername + "' is already taken. " +
                "Consider using an employee ID suffix to disambiguate."
            );
        }
        employee.setUsername(generatedUsername);
        employee.setPassword(passwordEncoder.encode("password123"));
        
        employee.setRole(req.role());
        employee.setSuspended(req.suspended());

        Employee saved = employeeRepository.save(employee);
        outboxService.append(new AdminActionEvent(
                "EMPLOYEE_CREATED", "Employee", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "EMPLOYEE_CREATED");
        return saved;
    }

    /** Updates an existing employee. */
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
        outboxService.append(new AdminActionEvent(
                "EMPLOYEE_UPDATED", "Employee", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "EMPLOYEE_UPDATED");
        return saved;
    }

    /** Marks an employee as deleted. */
    @Transactional
    public void delete(String id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
        employee.setDeletedAt(LocalDateTime.now());
        employeeRepository.save(employee);
        outboxService.append(new AdminActionEvent(
                "EMPLOYEE_DELETED", "Employee", id,
                jsonPayloadSerializer.serialize(employee), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "EMPLOYEE_DELETED");
    }

    /** Checks if an employee has pending tool returns. */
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
