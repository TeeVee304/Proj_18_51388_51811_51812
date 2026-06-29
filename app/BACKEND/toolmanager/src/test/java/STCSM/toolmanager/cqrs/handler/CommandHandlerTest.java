package STCSM.toolmanager.cqrs.handler;

import STCSM.toolmanager.cqrs.aggregate.AggregateConcurrencyException;
import STCSM.toolmanager.cqrs.command.CabinetCloseCommand;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.service.CabinetService;
import STCSM.toolmanager.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the optimistic-concurrency retry orchestration: convergence on
 * retry, exhaustion → {@link ConcurrencyExhaustedException}, and sibling-tool
 * isolation (a conflict on one tool must not abort the others).
 */
@ExtendWith(MockitoExtension.class)
class CommandHandlerTest {

    private static final int MAX_ATTEMPTS = 3;
    private static final String CAB = "CAB-1";
    private static final String EMP = "E-1";

    @Mock
    private ToolCommandExecutor executor;
    @Mock
    private CabinetService cabinetService;
    @Mock
    private EmployeeService employeeService;

    private CommandHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CommandHandler(executor, cabinetService, employeeService, MAX_ATTEMPTS, 0L);
    }

    private static CabinetCloseCommand command(String... toolIds) {
        CabinetCloseEventDTO dto = new CabinetCloseEventDTO();
        dto.setEmployeeId(EMP);
        dto.setTools(java.util.Arrays.stream(toolIds).map(id -> {
            CabinetCloseEventDTO.ToolStatusDTO t = new CabinetCloseEventDTO.ToolStatusDTO();
            t.setToolId(id);
            t.setPresent(false);
            return t;
        }).toList());
        return new CabinetCloseCommand(CAB, dto);
    }

    private void mastersExist() {
        when(cabinetService.exists(CAB)).thenReturn(true);
        when(employeeService.exists(EMP)).thenReturn(true);
    }

    @Test
    void appliesOnFirstAttempt() {
        mastersExist();
        when(executor.applyClose(any(), any(), any())).thenReturn(ToolCommandExecutor.Outcome.APPLIED);

        handler.handle(command("T1"));

        verify(executor, times(1)).applyClose(eq(CAB), eq(EMP), any());
    }

    @Test
    void retriesThenConverges() {
        mastersExist();
        when(executor.applyClose(any(), any(), any()))
                .thenThrow(new AggregateConcurrencyException("T1", 2, new RuntimeException()))
                .thenReturn(ToolCommandExecutor.Outcome.NOOP); // re-decide became a no-op

        handler.handle(command("T1"));

        verify(executor, times(2)).applyClose(eq(CAB), eq(EMP), any());
    }

    @Test
    void exhaustsAndThrowsListingTool() {
        mastersExist();
        when(executor.applyClose(any(), any(), any()))
                .thenThrow(new AggregateConcurrencyException("T1", 2, new RuntimeException()));

        ConcurrencyExhaustedException ex =
                assertThrows(ConcurrencyExhaustedException.class, () -> handler.handle(command("T1")));

        assertEquals(List.of("T1"), ex.getUnresolvedToolIds());
        verify(executor, times(MAX_ATTEMPTS)).applyClose(eq(CAB), eq(EMP), any());
    }

    @Test
    void siblingToolStillAppliedWhenAnotherConflicts() {
        mastersExist();
        // T1 always conflicts (exhausts); T2 applies cleanly.
        when(executor.applyClose(eq(CAB), eq(EMP), argThat(t -> "T1".equals(t.getToolId()))))
                .thenThrow(new AggregateConcurrencyException("T1", 2, new RuntimeException()));
        when(executor.applyClose(eq(CAB), eq(EMP), argThat(t -> "T2".equals(t.getToolId()))))
                .thenReturn(ToolCommandExecutor.Outcome.APPLIED);

        ConcurrencyExhaustedException ex =
                assertThrows(ConcurrencyExhaustedException.class, () -> handler.handle(command("T1", "T2")));

        assertEquals(List.of("T1"), ex.getUnresolvedToolIds());
        // T2 was still attempted despite T1's conflict.
        verify(executor).applyClose(eq(CAB), eq(EMP), argThat(t -> "T2".equals(t.getToolId())));
    }

    @Test
    void rejectsUnknownCabinet() {
        when(cabinetService.exists(CAB)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> handler.handle(command("T1")));
    }

    @Test
    void rejectsUnknownEmployee() {
        when(cabinetService.exists(CAB)).thenReturn(true);
        when(employeeService.exists(EMP)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> handler.handle(command("T1")));
    }
}
