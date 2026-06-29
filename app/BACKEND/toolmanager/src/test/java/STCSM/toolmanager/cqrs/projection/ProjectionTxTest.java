package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.model.ProjectionCheckpoint;
import STCSM.toolmanager.model.ProjectionDeadLetter;
import STCSM.toolmanager.repository.ProjectionCheckpointRepository;
import STCSM.toolmanager.repository.ProjectionDeadLetterRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the transactional core of the projection runtime: the
 * atomic apply+advance contract and the retry/dead-letter bookkeeping.
 */
@ExtendWith(MockitoExtension.class)
class ProjectionTxTest {

    private static final String NAME = "inventory";

    @Mock
    private ProjectionCheckpointRepository checkpointRepository;
    @Mock
    private ProjectionDeadLetterRepository deadLetterRepository;
    @InjectMocks
    private ProjectionTx tx;

    @Test
    void busyWhenCheckpointHeldElsewhere() {
        when(checkpointRepository.lockForProcessing(NAME)).thenReturn(Optional.empty());
        assertEquals(ProjectionTx.Outcome.BUSY, tx.applyNext(NAME, mock(EventLog.class), mock(EventHandler.class)));
    }

    @Test
    void idleWhenCaughtUp() {
        ProjectionCheckpoint cp = new ProjectionCheckpoint(NAME, 5);
        when(checkpointRepository.lockForProcessing(NAME)).thenReturn(Optional.of(cp));
        EventLog log = mock(EventLog.class);
        when(log.findFirstAfter(5)).thenReturn(Optional.empty());

        assertEquals(ProjectionTx.Outcome.IDLE, tx.applyNext(NAME, log, mock(EventHandler.class)));
        verify(checkpointRepository, never()).save(any());
    }

    @Test
    void appliesEventAndAdvancesCheckpoint() {
        ProjectionCheckpoint cp = new ProjectionCheckpoint(NAME, 5);
        when(checkpointRepository.lockForProcessing(NAME)).thenReturn(Optional.of(cp));
        EventLog log = mock(EventLog.class);
        when(log.findFirstAfter(5)).thenReturn(Optional.of(new EventLog.LoggedEvent(6, "ToolWithdrawnEvent", "{}")));
        EventHandler handler = mock(EventHandler.class);

        assertEquals(ProjectionTx.Outcome.PROCESSED, tx.applyNext(NAME, log, handler));
        verify(handler).handle("ToolWithdrawnEvent", "{}");
        assertEquals(6, cp.getLastEventId());
        assertEquals(0, cp.getFailureCount());
        verify(checkpointRepository).save(cp);
    }

    @Test
    void handlerFailureRollsBackWithoutAdvancing() {
        ProjectionCheckpoint cp = new ProjectionCheckpoint(NAME, 5);
        when(checkpointRepository.lockForProcessing(NAME)).thenReturn(Optional.of(cp));
        EventLog log = mock(EventLog.class);
        when(log.findFirstAfter(5)).thenReturn(Optional.of(new EventLog.LoggedEvent(6, "T", "{}")));
        EventHandler handler = mock(EventHandler.class);
        doThrow(new RuntimeException("boom")).when(handler).handle(any(), any());

        assertThrows(ProjectionHandlerException.class, () -> tx.applyNext(NAME, log, handler));
        assertEquals(5, cp.getLastEventId()); // unchanged
        verify(checkpointRepository, never()).save(any());
    }

    @Test
    void recordFailureIncrementsBelowThreshold() {
        ProjectionCheckpoint cp = new ProjectionCheckpoint(NAME, 5);
        when(checkpointRepository.findById(NAME)).thenReturn(Optional.of(cp));

        tx.recordFailure(NAME, new EventLog.LoggedEvent(6, "T", "{}"), "err");

        assertEquals(1, cp.getFailureCount());
        assertEquals(5, cp.getLastEventId());
        verify(deadLetterRepository, never()).save(any());
        verify(checkpointRepository).save(cp);
    }

    @Test
    void recordFailureDeadLettersAndSkipsAtThreshold() {
        ProjectionCheckpoint cp = new ProjectionCheckpoint(NAME, 5);
        cp.setFailureCount(ProjectionTx.MAX_ATTEMPTS - 1);
        when(checkpointRepository.findById(NAME)).thenReturn(Optional.of(cp));

        tx.recordFailure(NAME, new EventLog.LoggedEvent(6, "T", "{}"), "err");

        verify(deadLetterRepository).save(any(ProjectionDeadLetter.class));
        assertEquals(6, cp.getLastEventId()); // skipped past poison event
        assertEquals(0, cp.getFailureCount());
        verify(checkpointRepository).save(cp);
    }
}
