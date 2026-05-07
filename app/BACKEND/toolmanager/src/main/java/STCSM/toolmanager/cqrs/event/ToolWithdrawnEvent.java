package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Evento de domínio que sinaliza o levantamento de uma ferramenta do armário.
 *
 * @param toolId         Identificador único da ferramenta levantada.
 * @param cabinetId      Identificador do armário de onde a ferramenta foi extraída.
 * @param collaboratorId Identificador do técnico ou supervisor responsável pelo levantamento.
 * @param timestamp      Momento exato em que a ação de levantamento foi registada no armário.
 */
public record ToolWithdrawnEvent(
        String toolId,
        String cabinetId,
        String collaboratorId,
        LocalDateTime timestamp
) {}
