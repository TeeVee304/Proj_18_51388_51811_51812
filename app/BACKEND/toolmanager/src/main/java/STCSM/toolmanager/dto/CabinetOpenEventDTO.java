package STCSM.toolmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CabinetOpenEventDTO {
    @NotBlank
    @Size(max = 50)
    private String collaboratorId;
}