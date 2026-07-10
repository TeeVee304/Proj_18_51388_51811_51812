package STCSM.toolmanager.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO containing data required to register a new tool.
 *
 * <p>A new tool always starts in the {@code IN_CABINET} state — the initial
 * status is a business rule (see {@code ToolService.create}), not something
 * the client controls.
 *
 * @param id Unique identifier to assign
 * @param description Textual description of the tool
 */
public record CreateToolRequest(
    @NotBlank(message = "ID is required") String id,
    @NotBlank(message = "Description is required") String description
) {}
