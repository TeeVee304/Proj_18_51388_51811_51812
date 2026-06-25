package STCSM.toolmanager.security;

import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.repository.EmployeeRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Loads users from the employee table in the DB.
 * Only ADMIN role can login to the dashboard interface.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final EmployeeRepository repository;

    /**
     * Constructs the CustomUserDetailsService.
     *
     * @param repository The employee repository.
     */
    public CustomUserDetailsService(EmployeeRepository repository) {
        this.repository = repository;
    }

    /**
     * Loads a user by their username.
     *
     * @param username The username to load.
     * @return The user details.
     * @throws UsernameNotFoundException If the user is not found or cannot login.
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Employee employee = repository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        if (Boolean.TRUE.equals(employee.getSuspended())) {
            throw new UsernameNotFoundException("Account suspended: " + username);
        }

        if (employee.getPassword() == null || employee.getPassword().isEmpty()) {
            throw new UsernameNotFoundException("No password set for: " + username);
        }

        return new User(
                employee.getUsername(),
                employee.getPassword(),
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + employee.getRole().name()))
        );
    }
}
