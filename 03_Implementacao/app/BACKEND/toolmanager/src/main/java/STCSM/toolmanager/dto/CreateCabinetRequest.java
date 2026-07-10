package STCSM.toolmanager.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO containing data required to register a new cabinet.
 *
 * @param id Unique identifier to assign
 * @param location Physical deployment location
 * @param macAddress Cabinet's network MAC address
 * @param capacity Maximum number of tool slots
 * @param ipAddress Assigned network IP address
 */
public record CreateCabinetRequest(
    @NotBlank(message = "ID is required") @Size(max = 64, message = "ID too long") String id,
    @NotBlank(message = "Location is required") @Size(max = 255, message = "Location too long") String location,
    @NotBlank(message = "MAC address is required")
    @Pattern(regexp = "^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$", message = "Invalid MAC address format")
    String macAddress,
    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 1000, message = "Capacity must be at most 1000")
    Integer capacity,
    @Size(max = 45, message = "IP address too long") String ipAddress,
    @Size(min = 32, max = 128, message = "HMAC secret must be between 32 and 128 characters") String hmacSecret
) {}
