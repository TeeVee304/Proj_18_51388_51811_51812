package STCSM.toolmanager.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO carrying the data required for an employee to change their own password.
 *
 * @param currentPassword The employee's current (temporary) password
 * @param newPassword     The desired new password
 */
public record ChangePasswordRequest(
    @NotBlank(message = "Current password is required") String currentPassword,
    @NotBlank(message = "New password is required") String newPassword
) {}
