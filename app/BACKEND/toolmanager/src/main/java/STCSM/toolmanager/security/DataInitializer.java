package STCSM.toolmanager.security;

import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.repository.CollaboratorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Runs at startup. Creates default SUPERVISOR user if none exists.
 *
 * This guarantees the BCrypt hash ALWAYS matches the password — no manual
 * SQL hash generation needed.
 *
 * ⚠️ In production: remove or replace this with a secure onboarding flow.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final CollaboratorRepository repository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(CollaboratorRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {

        // Supervisor 1 — full access
        if (repository.findByUsername("supervisor").isEmpty()) {
            Collaborator supervisor = new Collaborator();
            supervisor.setId("SUP01");
            supervisor.setFirstName("Carlos");
            supervisor.setLastName("Melo");
            supervisor.setUsername("supervisor");
            supervisor.setPassword(passwordEncoder.encode("supervisor123"));
            supervisor.setRole(Collaborator.Role.SUPERVISOR);
            supervisor.setSuspended(false);
            repository.save(supervisor);
            log.info("✅ Default supervisor created: username='supervisor' / password='supervisor123'");
        }

        // Technician test users (no dashboard access — hardware HMAC only)
        createTechnicianIfMissing("T001", "Ana",   "Silva",   "ana.silva");
        createTechnicianIfMissing("T002", "Bruno", "Costa",   "bruno.costa");
        createTechnicianIfMissing("T003", "Diana", "Ferreira","diana.f");
    }

    private void createTechnicianIfMissing(String id, String first, String last, String username) {
        if (!repository.existsById(id)) {
            Collaborator tech = new Collaborator();
            tech.setId(id);
            tech.setFirstName(first);
            tech.setLastName(last);
            tech.setUsername(username);
            tech.setPassword(null); // No dashboard login
            tech.setRole(Collaborator.Role.TECHNICIAN);
            tech.setSuspended(false);
            repository.save(tech);
            log.info("✅ Technician created: id='{}' username='{}'", id, username);
        }
    }
}
