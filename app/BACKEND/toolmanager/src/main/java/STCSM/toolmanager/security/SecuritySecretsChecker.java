package STCSM.toolmanager.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class SecuritySecretsChecker implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SecuritySecretsChecker.class);

    private static final String DEFAULT_JWT_SECRET = "8A4B6C9D2E1F3A5B7C9D0E2F4A6B8C0D1E3F5A7B9C1D3E5F7A9B1C3D5E7F9A1C";
    private static final String DEFAULT_HMAC_SECRET = "4B6C9D2E1F3A5B7C9D0E2F4A6B8C0D1E3F5A7B9C1D3E5F7A9B1C3D5E7F9A1C3E";
    private static final String DEFAULT_JASYPT_PASSWORD = "STCSM_Master_Key_2026";

    private final String jwtSecret;
    private final String hmacSecret;
    private final String jasyptPassword;
    private final Environment environment;

    public SecuritySecretsChecker(@Value("${stcsm.security.jwt-secret}") String jwtSecret, @Value("${stcsm.security.hmac-secret}") String hmacSecret, @Value("${jasypt.encryptor.password}") String jasyptPassword, Environment environment) {
        this.jwtSecret = jwtSecret;
        this.hmacSecret = hmacSecret;
        this.jasyptPassword = jasyptPassword;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (jwtSecret == null || jwtSecret.trim().isEmpty()) {
            throw new IllegalStateException("Falha de seguranca: JWT_SECRET nao está definido no ambiente!");
        }
        if (hmacSecret == null || hmacSecret.trim().isEmpty()) {
            throw new IllegalStateException("Falha de seguranca: HMAC_SECRET nao está definido no ambiente!");
        }
        if (jasyptPassword == null || jasyptPassword.trim().isEmpty() || "STCSM_Master_Key_2026".equals(jasyptPassword)) {
            boolean prod = Arrays.asList(environment.getActiveProfiles()).contains("prod");
            if (prod) {
                throw new IllegalStateException("Falha de seguranca: JASYPT_ENCRYPTOR_PASSWORD nao definido ou usa valor padrao em profile prod!");
            }
            log.warn("JASYPT_ENCRYPTOR_PASSWORD nao definido ou usa valor padrao de desenvolvimento.");
        }
    }
}
