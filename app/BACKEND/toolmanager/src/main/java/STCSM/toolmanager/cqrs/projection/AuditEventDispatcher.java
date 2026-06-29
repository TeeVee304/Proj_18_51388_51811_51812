package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.cqrs.projector.AuditProjector;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/**
 * {@link EventHandler} that relays outbox events to the audit read model.
 */
@Component
public class AuditEventDispatcher implements EventHandler {

    private final ObjectMapper objectMapper;
    private final AuditProjector auditProjector;

    public AuditEventDispatcher(ObjectMapper objectMapper, AuditProjector auditProjector) {
        this.objectMapper = objectMapper;
        this.auditProjector = auditProjector;
    }

    @Override
    public void handle(String eventType, String payload) {
        if (!"AdminActionEvent".equals(eventType)) {
            return;
        }
        auditProjector.applyAdminAction(deserialize(payload));
    }

    private AdminActionEvent deserialize(String payload) {
        try {
            return objectMapper.readValue(payload, AdminActionEvent.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize AdminActionEvent", e);
        }
    }
}
