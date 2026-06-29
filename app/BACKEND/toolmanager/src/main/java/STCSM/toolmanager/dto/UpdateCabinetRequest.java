package STCSM.toolmanager.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * DTO containing data required to update an existing cabinet.
 *
 * @param location Physical deployment location
 * @param macAddress Cabinet's network MAC address
 * @param capacity Maximum number of tool slots
 * @param ipAddress Assigned network IP address
 */
public record UpdateCabinetRequest(
    @NotBlank(message = "Location is required") String location,
    @NotBlank(message = "MAC address is required") String macAddress,
    @NotNull(message = "Capacity is required") @Min(value = 1, message = "Capacity must be at least 1") Integer capacity,
    String ipAddress
) {}
