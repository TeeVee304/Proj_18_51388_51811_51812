package STCSM.toolmanager.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Serializes objects into JSON payloads.
 */
@Component
@RequiredArgsConstructor
public class JsonPayloadSerializer {

    private final ObjectMapper objectMapper;

    /**
     * Serializes the given entity into a JSON string.
     *
     * @param entity The object to serialize.
     * @return The JSON string representation of the entity.
     */
    public String serialize(Object entity) {
        try {
            return objectMapper.writeValueAsString(entity);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize entity payload", e);
        }
    }
}
