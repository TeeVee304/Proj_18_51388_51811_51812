package STCSM.toolmanager.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO for an administrator forcing a tool's status directly (UC04 - Forcar Transicao de
 * Estado), bypassing the normal withdraw/return event-sourced flow. The reason is required
 * so every override leaves a mandatory audit trail explaining why the safety invariant of
 * "only the cabinet decides status" was bypassed.
 */
public record ForceStatusRequest(
        @NotBlank(message = "Status is required") String newStatus,
        @NotBlank(message = "Reason is required") String reason
) {}
