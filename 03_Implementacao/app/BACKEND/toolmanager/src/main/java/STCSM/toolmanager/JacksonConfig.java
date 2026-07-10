package STCSM.toolmanager;

import com.fasterxml.jackson.databind.DeserializationFeature;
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
     * <p>Because this bean replaces Spring Boot's autoconfigured ObjectMapper
     * entirely, none of the {@code spring.jackson.*} defaults apply to it —
     * including the usually-lenient handling of unknown JSON properties.
     * Plain {@code new ObjectMapper()} fails a request body containing any
     * field the target DTO doesn't declare, which would break clients that
     * send a superset of fields (e.g. extra bookkeeping fields the API
     * ignores). Explicitly disabling that keeps the API tolerant, matching
     * normal Spring Boot behavior.
     *
     * @return the configured ObjectMapper.
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }
}
