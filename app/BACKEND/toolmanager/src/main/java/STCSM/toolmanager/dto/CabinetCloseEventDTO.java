package STCSM.toolmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.List;

@Data
public class CabinetCloseEventDTO {
    @NotBlank
    @Size(max = 50)
    private String collaboratorId;
    private List<ToolStatusDTO> tools;

    @Data
    public static class ToolStatusDTO {
        @NotBlank
        @Size(max = 100)
        private String toolId;
        private boolean present;
    }
}