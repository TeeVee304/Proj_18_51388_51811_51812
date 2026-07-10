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
     *
     * <p>Bootstraps the admin account exactly once. As documented in the README,
     * credentials are seeded on the very first boot (or migrated once from a
     * legacy row) and are never reset afterwards — an admin who changes their
     * password keeps it across restarts.
     *
     * @param args incoming application arguments
     */
    @Override
    public void run(ApplicationArguments args) {
        java.util.Optional<Employee> legacy = repository.findByUsername("admin");
        Employee admin;

        if (legacy.isPresent()) {
            /**
             * One-time migration: an older seed inserted A001 under username
             * "admin" with a different password hash. Rename it to the documented
             * username and reset to the documented default so it is usable; this
             * branch only ever matches once, since afterwards the username is
             * "carlos.melo@tap.pt" and findByUsername("admin") no longer matches.
             */
            admin = legacy.get();
            admin.setUsername("carlos.melo@tap.pt");
            admin.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
            admin.setMustChangePassword(false);
            log.info("Legacy admin account migrated to the documented username; password reset to the documented default.");
        } else {
            java.util.Optional<Employee> existing = repository.findById("A001");
            if (existing.isPresent()) {
                /**
                 * Already bootstrapped in a previous run: leave credentials alone,
                 * including any password the admin has since chosen themselves.
                 */
                admin = existing.get();
            } else {
                admin = new Employee();
                admin.setId("A001");
                admin.setFirstName("Carlos");
                admin.setLastName("Melo");
                admin.setUsername("carlos.melo@tap.pt");
                admin.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
                /**
                 * The bootstrap admin uses the documented default password on
                 * purpose; never force it through the first-login password change.
                 */
                admin.setMustChangePassword(false);
                log.info("Bootstrap admin account created with the documented default password.");
            }
        }

        /**
         * Role and suspension are still enforced on every boot as a break-glass
         * safety net (the seeded admin can never be permanently locked out by a
         * bad role change or an accidental suspension) — this does not touch
         * credentials, so it does not conflict with the "never reset" guarantee.
         */
        admin.setRole(Employee.Role.ADMIN);
        admin.setSuspended(false);
        repository.save(admin);

        repository.findAll().stream()
            .filter(e -> e.getPassword() == null || e.getPassword().isEmpty())
            .forEach(e -> {
                e.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
                repository.save(e);
            });
    }
}