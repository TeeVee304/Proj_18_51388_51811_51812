package STCSM.toolmanager.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


/**
 * Utility component for serializing objects to JSON payloads.
 * Acts as an infrastructure service for generating JSON strings using Jackson's ObjectMapper.
 */
@Component
@RequiredArgsConstructor
public class JsonPayloadSerializer {

    private final ObjectMapper objectMapper;

    /**
     * Serializes the given entity object into a JSON string.
     *
     * @param entity the object to serialize
     * @return a JSON string representation of the object
     * @throws IllegalStateException if JSON processing fails
     */
    public String serialize(Object entity) {
        try {
            return objectMapper.writeValueAsString(entity);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize entity payload", e);
        }
    }
}
