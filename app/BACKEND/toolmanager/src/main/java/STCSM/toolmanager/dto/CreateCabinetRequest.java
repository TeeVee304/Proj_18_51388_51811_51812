package STCSM.toolmanager.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Data transfer object for creating a new cabinet.
 */
public record CreateCabinetRequest(
    @NotBlank(message = "ID is required") String id,
    @NotBlank(message = "Location is required") String location,
    @NotBlank(message = "MAC address is required") String macAddress,
    @NotNull(message = "Capacity is required") @Min(value = 1, message = "Capacity must be at least 1") Integer capacity,
    String ipAddress
) {}
