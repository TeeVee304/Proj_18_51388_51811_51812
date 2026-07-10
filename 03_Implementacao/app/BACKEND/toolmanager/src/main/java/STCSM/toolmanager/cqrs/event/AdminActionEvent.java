package STCSM.toolmanager.cqrs.event;

/**
 * Event representing an administrative action performed within the system.
 *
 * @param actionType  the type of action performed
 * @param entityType  the type of entity affected
 * @param entityId    the identifier of the affected entity
 * @param payload     the payload containing action details
 * @param performedBy the identifier of the user who performed the action
 */
public record AdminActionEvent(
        String actionType,
        String entityType,
        String entityId,
        String payload,
        String performedBy
) {}
