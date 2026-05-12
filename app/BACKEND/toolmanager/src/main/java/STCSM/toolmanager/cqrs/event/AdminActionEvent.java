package STCSM.toolmanager.cqrs.event;

/**
 * Evento de aplicação Spring (não persistido no Event Store operacional)
 * que transporta metadados de uma ação administrativa sobre dados-mestre.
 *
 * Publicado pelos serviços CRUD e consumido assincronamente pelo AuditEventListener.
 *
 * @param actionType  Tipo de ação, ex.: TOOL_DELETED, CABINET_UPDATED.
 * @param entityType  Nome da entidade afetada, ex.: Tool, Cabinet.
 * @param entityId    Identificador da entidade afetada.
 * @param payload     Snapshot JSON dos campos relevantes da entidade.
 * @param performedBy Identificador do operador (usa "system" sem autenticação).
 */
public record AdminActionEvent(
        String actionType,
        String entityType,
        String entityId,
        String payload,
        String performedBy
) {}
