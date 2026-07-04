package STCSM.toolmanager.security;

import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;


/**
 * Application runner responsible for initializing essential data on startup.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    /** Default password for the bootstrapped admin and seeded accounts. */
    private static final String DEFAULT_PASSWORD = "password123";

    private final EmployeeRepository repository;
    private final PasswordEncoder passwordEncoder;

    
    /**
     * Constructs the DataInitializer.
     *
     * @param repository the employee repository
     * @param passwordEncoder the encoder used for hashing passwords
     */
    public DataInitializer(EmployeeRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    
    /**
     * Executes logic after the application context is loaded.
     * Ensures an admin user exists and sets default passwords for users missing them.
     *
     * @param args incoming application arguments
     */
    @Override
    public void run(ApplicationArguments args) {
        Employee admin = repository.findByUsername("admin").orElseGet(() -> 
            repository.findById("A001").orElseGet(() -> {
                Employee e = new Employee();
                e.setId("A001");
                e.setFirstName("Carlos");
                e.setLastName("Melo");
                e.setRole(Employee.Role.ADMIN);
                e.setSuspended(false);
                return e;
            })
        );

        admin.setUsername("carlos.melo@tap.pt");
        // Ensure the documented admin credentials always work. Reset the password
        // when it is missing, blank, or does not verify against the default. This
        // self-heals a persistent database that still holds a legacy admin row
        // (older seeds inserted A001 with username "admin" and a different hash):
        // the account gets renamed here, but without this check its stale password
        // would survive and lock the admin out permanently.
        String stored = admin.getPassword();
        if (stored == null || stored.isBlank()
                || !passwordEncoder.matches(DEFAULT_PASSWORD, stored)) {
            admin.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
            log.info("Admin password normalized to the documented default.");
        }
        admin.setRole(Employee.Role.ADMIN);
        admin.setSuspended(false);
        // The bootstrap admin uses the documented default password on purpose;
        // never force it through the first-login password change.
        admin.setMustChangePassword(false);
        repository.save(admin);
        log.info("Default admin credentials configured successfully.");


        repository.findAll().stream()
            .filter(e -> e.getPassword() == null || e.getPassword().isEmpty())
            .forEach(e -> {
                e.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
                repository.save(e);
            });
    }
}
