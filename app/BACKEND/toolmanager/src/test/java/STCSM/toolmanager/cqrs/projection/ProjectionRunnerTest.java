package STCSM.toolmanager.cqrs.projection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the drain loop: process-until-idle, and stop-the-line +
 * failure recording when an event cannot be applied.
 */
@ExtendWith(MockitoExtension.class)
class ProjectionRunnerTest {

    private static final String NAME = "inventory";

    @Mock
    private ProjectionTx tx;
    @InjectMocks
    private ProjectionRunner runner;

    @Test
    void drainsUntilIdle() {
        EventLog log = mock(EventLog.class);
        EventHandler handler = mock(EventHandler.class);
        when(tx.applyNext(eq(NAME), any(), any()))
                .thenReturn(ProjectionTx.Outcome.PROCESSED)
                .thenReturn(ProjectionTx.Outcome.PROCESSED)
                .thenReturn(ProjectionTx.Outcome.IDLE);

        boolean applied = runner.drain(NAME, log, handler, 10);

        assertTrue(applied);
        verify(tx, times(3)).applyNext(eq(NAME), any(), any());
    }

    @Test
    void stopsTheLineAndRecordsFailure() {
        EventLog log = mock(EventLog.class);
        EventHandler handler = mock(EventHandler.class);
        EventLog.LoggedEvent poison = new EventLog.LoggedEvent(7, "T", "{}");
        when(tx.applyNext(eq(NAME), any(), any()))
                .thenThrow(new ProjectionHandlerException(poison, new RuntimeException("x")));

        boolean applied = runner.drain(NAME, log, handler, 10);

        assertFalse(applied);
        verify(tx).recordFailure(eq(NAME), eq(poison), anyString());
        verify(tx, times(1)).applyNext(eq(NAME), any(), any()); // stopped after the failure
    }
}
