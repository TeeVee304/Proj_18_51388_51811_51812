package STCSM.toolmanager.dto;

import lombok.Data;
import java.util.List;

@Data
public class CabinetCloseEventDTO {
    private String collaboratorId;
    private List<ToolStatusDTO> tools;

    @Data
    public static class ToolStatusDTO {
        private String toolId;
        private boolean present;
    }
}
