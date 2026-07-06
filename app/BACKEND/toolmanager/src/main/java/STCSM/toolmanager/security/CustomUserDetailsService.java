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
 * Service that loads user-specific data during authentication.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final EmployeeRepository repository;

    
    /**
     * Constructs the CustomUserDetailsService.
     *
     * @param repository the employee repository
     */
    public CustomUserDetailsService(EmployeeRepository repository) {
        this.repository = repository;
    }

    
    /**
     * Loads a user's details given their username.
     *
     * @param username the username identifying the user
     * @return UserDetails containing the user's credentials and authorities
     * @throws UsernameNotFoundException if the user cannot be found, is suspended, or has no password
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Employee employee = repository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        if (employee.getDeletedAt() != null) {
            throw new UsernameNotFoundException("Account removed: " + username);
        }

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
