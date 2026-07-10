package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.cqrs.projector.AuditProjector;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/**
 * Dispatcher responsible for handling and deserializing audit-related domain events.
 * It delegates the application of these events to the AuditProjector.
 */
@Component
public class AuditEventDispatcher implements EventHandler {

    private final ObjectMapper objectMapper;
    private final AuditProjector auditProjector;

    /**
     * Constructs a new AuditEventDispatcher.
     *
     * @param objectMapper   the object mapper for JSON deserialization
     * @param auditProjector the projector to apply deserialized audit events
     */
    public AuditEventDispatcher(ObjectMapper objectMapper, AuditProjector auditProjector) {
        this.objectMapper = objectMapper;
        this.auditProjector = auditProjector;
    }

    /**
     * Handles an incoming event by deserializing its payload and applying it if applicable.
     *
     * @param eventType the type name of the event
     * @param payload   the JSON payload of the event
     */
    @Override
    public void handle(String eventType, String payload) {
        if (!"AdminActionEvent".equals(eventType)) {
            return;
        }
        auditProjector.applyAdminAction(deserialize(payload));
    }

    /**
     * Deserializes the JSON payload into an AdminActionEvent.
     *
     * @param payload the JSON payload
     * @return the deserialized AdminActionEvent
     * @throws IllegalStateException if deserialization fails
     */
    private AdminActionEvent deserialize(String payload) {
        try {
            return objectMapper.readValue(payload, AdminActionEvent.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize AdminActionEvent", e);
        }
    }
}
