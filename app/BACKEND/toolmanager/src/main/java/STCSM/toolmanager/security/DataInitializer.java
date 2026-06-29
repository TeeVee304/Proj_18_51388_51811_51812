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
        if (admin.getPassword() == null || admin.getPassword().isBlank()) {
            admin.setPassword(passwordEncoder.encode("password123"));
        }
        admin.setRole(Employee.Role.ADMIN);
        admin.setSuspended(false);
        repository.save(admin);
        log.info("Default admin credentials configured successfully.");

        
        repository.findAll().stream()
            .filter(e -> e.getPassword() == null || e.getPassword().isEmpty())
            .forEach(e -> {
                e.setPassword(passwordEncoder.encode("password123"));
                repository.save(e);
            });
    }
}
