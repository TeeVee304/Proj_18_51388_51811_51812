package STCSM.toolmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for the Toolmanager service.
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class ToolmanagerApplication {

	/**
	 * Main method to start the Spring Boot application.
	 *
	 * @param args Command line arguments.
	 */
	public static void main(String[] args) {
		SpringApplication.run(ToolmanagerApplication.class, args);
	}

}
