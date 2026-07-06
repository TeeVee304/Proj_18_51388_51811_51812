package STCSM.toolmanager.dto;

import java.time.LocalDateTime;

public record LoanHistoryDTO(LoanKey id, ToolRef tool, EmployeeRef employee, LocalDateTime returnDate) {

    public record LoanKey(String toolId, String employeeId, LocalDateTime withdrawalDate) {}

    public record ToolRef(String id, String description) {}

    public record EmployeeRef(String id, String firstName, String lastName, LocalDateTime deletedAt) {}
}
