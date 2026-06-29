package STCSM.toolmanager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
/**
 * Configuration for Jackson ObjectMapper.
 */
@Configuration
public class JacksonConfig {

    /**
     * Creates and configures the ObjectMapper bean.
     * Registers modules such as JavaTimeModule for Java 8 date/time support.
     *
     * @return the configured ObjectMapper.
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
}
