package STCSM.toolmanager.security;

import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.repository.CollaboratorRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Loads users from the collaborator table in the DB.
 * Only SUPERVISOR role can login (TECHNICIANs use HMAC-signed hardware events).
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final CollaboratorRepository repository;

    public CustomUserDetailsService(CollaboratorRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Collaborator collaborator = repository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        if (Boolean.TRUE.equals(collaborator.getSuspended())) {
            throw new UsernameNotFoundException("Account suspended: " + username);
        }

        // Only supervisors can log into the dashboard
        if (collaborator.getRole() != Collaborator.Role.SUPERVISOR) {
            throw new UsernameNotFoundException("Access denied — only SUPERVISOR can login");
        }
        System.out.println("Loading user: " + username);
        System.out.println("Found: " + collaborator.getUsername() + " role: " + collaborator.getRole());
        System.out.println("Password match test: " + (collaborator.getPassword() != null));
        System.out.println("Password hash from DB: " + collaborator.getPassword());
        return new User(
                collaborator.getUsername(),
                collaborator.getPassword(),
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_SUPERVISOR"))
        );
    }
}
