package STCSM.toolmanager.dto;

import lombok.Data;
import java.util.List;

/**
 * DTO representing the payload received when a cabinet is closed.
 */
@Data
public class CabinetCloseEventDTO {
    /**
     * Identifier of the employee closing the cabinet.
     */
    private String employeeId;

    /**
     * List indicating the presence status of tools.
     */
    private List<ToolStatusDTO> tools;

    /**
     * DTO for individual tool presence status during a cabinet close event.
     */
    @Data
    public static class ToolStatusDTO {
        /**
         * Identifier of the monitored tool.
         */
        private String toolId;

        /**
         * Flag indicating if the tool is physically present in the cabinet.
         */
        private boolean present;
    }
}
