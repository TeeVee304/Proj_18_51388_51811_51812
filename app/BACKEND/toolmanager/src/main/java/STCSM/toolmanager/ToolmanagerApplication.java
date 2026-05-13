package STCSM.toolmanager;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.nio.file.Paths;

@SpringBootApplication
public class ToolmanagerApplication {

    public static void main(String[] args) {

        SpringApplication app = new SpringApplication(ToolmanagerApplication.class);
        var context = app.run(args);
        var env = context.getEnvironment();
        System.out.println("PWD = " + Paths.get("").toAbsolutePath());
        System.out.println("HMAC_SECRET_LEN = " + env.getProperty("stcsm.security.hmac-secret").length());
        System.out.println("HMAC_SECRET_RAW = " + env.getProperty("stcsm.security.hmac-secret"));
        System.out.println("DB_URL      = " + env.getProperty("spring.datasource.url"));
        System.out.println("DB_USERNAME = " + env.getProperty("spring.datasource.username"));
        System.out.println("JASYPT_PASS = " + env.getProperty("jasypt.encryptor.password"));
        System.out.println("JWT_SECRET  = " + env.getProperty("stcsm.security.jwt-secret"));
        System.out.println("HMAC_SECRET = " + env.getProperty("stcsm.security.hmac-secret"));
    }

}
