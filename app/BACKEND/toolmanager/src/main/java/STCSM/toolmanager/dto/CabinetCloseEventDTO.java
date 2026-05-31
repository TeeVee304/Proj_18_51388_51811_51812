package STCSM.toolmanager.dto;

import lombok.Data;
import java.util.List;

/**
 * Data transfer object representing a cabinet close event.
 */
@Data
public class CabinetCloseEventDTO {
    private String employeeId;
    private List<ToolStatusDTO> tools;

    /**
     * Data transfer object representing the status of a tool inside the cabinet.
     */
    @Data
    public static class ToolStatusDTO {
        private String toolId;
        private boolean present;
    }
}
