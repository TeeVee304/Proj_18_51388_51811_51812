package STCSM.toolmanager.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO containing data allowed when editing an existing tool.
 *
 * <p>Status transitions go through the withdraw/return event-sourced flow
 * (see {@code CommandHandler}), not a raw field update — so this DTO
 * intentionally only exposes the description.
 *
 * @param description Updated textual description of the tool
 */
public record UpdateToolRequest(
    @NotBlank(message = "Description is required") String description
) {}
