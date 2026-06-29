package STCSM.toolmanager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for Jackson JSON processing.
 */
@Configuration
public class JacksonConfig {

    /**
     * Creates and configures the ObjectMapper bean.
     *
     * @return The configured ObjectMapper instance.
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        // Note: the record-based domain events (ToolWithdrawnEvent, etc.) are
        // deserialized via Jackson's native record support (it reads component
        // names from java.lang.Class#getRecordComponents), so no parameter-names
        // module is required.
        return mapper;
    }
}
