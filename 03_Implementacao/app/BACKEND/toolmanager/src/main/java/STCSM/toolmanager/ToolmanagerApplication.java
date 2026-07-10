package STCSM.toolmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
/**
 * Main application class for the Tool Manager Spring Boot backend.
 * Enables asynchronous execution and task scheduling.
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class ToolmanagerApplication {

	/**
	 * Application entry point.
	 *
	 * @param args command-line arguments.
	 */
	public static void main(String[] args) {
		SpringApplication.run(ToolmanagerApplication.class, args);
	}

}
