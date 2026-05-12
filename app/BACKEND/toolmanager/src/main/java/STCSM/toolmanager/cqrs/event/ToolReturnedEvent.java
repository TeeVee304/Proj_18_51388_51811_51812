package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

public record ToolReturnedEvent(
        String toolId,
        String cabinetId,
        String employeeId,
        LocalDateTime timestamp
) {}
