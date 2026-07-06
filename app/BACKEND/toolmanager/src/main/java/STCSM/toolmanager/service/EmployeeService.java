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

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


/**
 * Service encapsulating business rules for employee management.
 * Handles employee creation, updating, deletion, and clearance checks.
 */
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
    private final STCSM.toolmanager.security.PasswordBreachService passwordBreachService;

    private static final String PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%^&*";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(20);
        for (int i = 0; i < 20; i++) {
            sb.append(PASSWORD_CHARS.charAt(SECURE_RANDOM.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }

    public record EmployeeCreationResult(Employee employee, String temporaryPassword) {}

    private void validatePasswordPolicy(String password) {
        if (password.length() < 12) {
            throw new IllegalArgumentException("Password must be at least 12 characters long.");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new IllegalArgumentException("Password must contain at least one letter and one digit.");
        }
        // NIST SP 800-63B §5.1.1.2: reject passwords known from breach corpuses.
        if (passwordBreachService.isBreached(password)) {
            throw new IllegalArgumentException(
                    "This password has appeared in a known data breach. Please choose a different one.");
        }
    }

    /**
     * Retrieves all employees.
     *
     * @return a list of all employees
     */
    public List<Employee> getAll() {
        return employeeRepository.findByDeletedAtIsNull();
    }

    /**
     * Retrieves an employee by their ID.
     *
     * @param id the employee ID
     * @return the Employee entity
     * @throws EntityNotFoundException if the employee is not found
     */
    public Employee getById(String id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
    }

    /**
     * Checks if an employee exists by their ID.
     *
     * @param id the employee ID
     * @return true if the employee exists, false otherwise
     */
    public boolean exists(String id) {
        return employeeRepository.existsById(id);
    }

    /**
     * Creates a new employee with a generated username and default password.
     *
     * @param req the employee creation request
     * @return the newly created Employee entity
     * @throws IllegalStateException if the generated username is already taken
     */
    @Transactional
    public EmployeeCreationResult create(CreateEmployeeRequest req) {
        Employee employee;
        Optional<Employee> existingById = employeeRepository.findByIdIncludingDeleted(req.id());
        if (existingById.isPresent()) {
            Employee current = existingById.get();
            if (current.getDeletedAt() == null) {
                throw new IllegalStateException("Employee id '" + req.id() + "' is already in use.");
            }
            employee = current;
            employee.setDeletedAt(null);
        } else {
            employee = new Employee();
            employee.setId(req.id());
        }
        employee.setFirstName(req.firstName());
        employee.setLastName(req.lastName());

        String generatedUsername = req.firstName().trim().toLowerCase() + "." + req.lastName().trim().toLowerCase() + "@tap.pt";
        Optional<Employee> usernameHolder = employeeRepository.findByUsernameIncludingDeleted(generatedUsername);
        if (usernameHolder.isPresent() && !usernameHolder.get().getId().equals(employee.getId())) {
            Employee holder = usernameHolder.get();
            if (holder.getDeletedAt() == null) {
                throw new IllegalStateException(
                    "Username '" + generatedUsername + "' is already taken. " +
                    "Consider using an employee ID suffix to disambiguate."
                );
            }
            holder.setUsername(generatedUsername + ".removed." + holder.getId());
            employeeRepository.saveAndFlush(holder);
        }
        employee.setUsername(generatedUsername);
        String temporaryPassword = generateTemporaryPassword();
        employee.setPassword(passwordEncoder.encode(temporaryPassword));
        employee.setMustChangePassword(true);

        employee.setRole(req.role());
        employee.setSuspended(req.suspended());

        Employee saved = employeeRepository.save(employee);
        outboxService.append(new AdminActionEvent(
                "EMPLOYEE_CREATED", "Employee", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "EMPLOYEE_CREATED");
        return new EmployeeCreationResult(saved, temporaryPassword);
    }

    /**
     * Updates an existing employee's details.
     * Optionally updates the password if provided.
     *
     * @param id  the employee ID
     * @param req the update request containing new details
     * @return the updated Employee entity
     * @throws EntityNotFoundException if the employee is not found
     */
    @Transactional
    public Employee update(String id, UpdateEmployeeRequest req) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
        
        employee.setFirstName(req.firstName());
        employee.setLastName(req.lastName());
        employee.setUsername(req.username());
        if (req.password() != null && !req.password().isBlank()) {
            validatePasswordPolicy(req.password());
            employee.setPassword(passwordEncoder.encode(req.password()));
            // An admin-set password is known to the admin; force the employee to
            // rotate it on next login, same as a freshly created account.
            employee.setMustChangePassword(true);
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

    /**
     * Self-service password change for the authenticated employee. Verifies the
     * current password, enforces the password policy on the new one, forbids
     * reusing the current password, persists the new hash and clears the
     * "must change password" flag.
     *
     * @param username        the authenticated employee's username
     * @param currentPassword the employee's current (temporary) password
     * @param newPassword     the desired new password
     * @throws EntityNotFoundException  if no such employee exists
     * @throws IllegalArgumentException if the current password is wrong, the new
     *                                  password violates policy, or it repeats the current one
     */
    @Transactional
    public void changeOwnPassword(String username, String currentPassword, String newPassword) {
        Employee employee = employeeRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + username));

        if (currentPassword == null || !passwordEncoder.matches(currentPassword, employee.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        validatePasswordPolicy(newPassword);
        if (passwordEncoder.matches(newPassword, employee.getPassword())) {
            throw new IllegalArgumentException("New password must be different from the current one.");
        }

        employee.setPassword(passwordEncoder.encode(newPassword));
        employee.setMustChangePassword(false);
        employeeRepository.save(employee);

        outboxService.append(new AdminActionEvent(
                "PASSWORD_CHANGED", "Employee", employee.getId(),
                jsonPayloadSerializer.serialize(EmployeeDTO.from(employee)), employee.getId()
        ));
    }

    /**
     * Soft deletes an employee by setting their deletedAt timestamp.
     *
     * @param id the employee ID
     * @throws EntityNotFoundException if the employee is not found
     */
    @Transactional
    public void delete(String id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found with id: " + id));
        int openLoans = loanRepository.findOpenLoansByEmployeeId(id).size();
        if (openLoans > 0) {
            throw new IllegalStateException(
                "Cannot remove employee '" + id + "': " + openLoans +
                " tool(s) still checked out. The employee must return all tools first.");
        }
        String payload = jsonPayloadSerializer.serialize(employee);
        String currentUsername = employee.getUsername() != null ? employee.getUsername() : id;
        employee.setDeletedAt(LocalDateTime.now());
        employee.setSuspended(true);
        employee.setUsername("removed." + id + "." + currentUsername);
        employee.setMustChangePassword(false);
        employeeRepository.save(employee);
        outboxService.append(new AdminActionEvent(
                "EMPLOYEE_DELETED", "Employee", id,
                payload, "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "EMPLOYEE_DELETED");
    }

    /**
     * Checks if an employee is clear to exit, meaning they have no outstanding open tool loans.
     *
     * @param id the employee ID
     * @return a DTO indicating clearance status and any pending returns
     * @throws EntityNotFoundException if the employee is not found
     */
    public EmployeeClearanceDTO checkExitClearance(String id) {
        if (!employeeRepository.existsById(id)) {
            throw new EntityNotFoundException("Employee not found with id: " + id);
        }

        List<Loan> openLoans = loanRepository.findOpenLoansByEmployeeId(id);

        List<PendingReturnDTO> pending = openLoans.stream()
                .map(l -> new PendingReturnDTO(
                        l.getId().getToolId(),
                        l.getTool() != null ? l.getTool().getDescription() : null,
                        l.getId().getWithdrawalDate().toString()
                ))
                .toList();

        return new EmployeeClearanceDTO(id, pending.isEmpty(), pending);
    }
}
