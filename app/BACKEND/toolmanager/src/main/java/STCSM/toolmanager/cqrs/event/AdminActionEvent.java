package STCSM.toolmanager.cqrs.event;

/**
 * Spring application event (not persisted in the operational Event Store)
 * that carries metadata of an administrative action on master data.
 *
 * Published by CRUD services and consumed asynchronously by the AuditEventListener.
 *
 * @param actionType  Action type, e.g.: TOOL_DELETED, CABINET_UPDATED.
 * @param entityType  Affected entity name, e.g.: Tool, Cabinet.
 * @param entityId    Affected entity identifier.
 * @param payload     JSON snapshot of the entity's relevant fields.
 * @param performedBy Operator identifier (uses "system" without authentication).
 */
public record AdminActionEvent(
        String actionType,
        String entityType,
        String entityId,
        String payload,
        String performedBy
) {}
