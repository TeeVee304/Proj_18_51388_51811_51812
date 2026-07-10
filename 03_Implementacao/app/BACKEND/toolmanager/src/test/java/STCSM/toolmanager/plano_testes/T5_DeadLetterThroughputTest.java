package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.cqrs.projection.EventHandler;
import STCSM.toolmanager.cqrs.projection.EventLog;
import STCSM.toolmanager.cqrs.projection.ProjectionRunner;
import STCSM.toolmanager.cqrs.projection.ProjectionTx;
import STCSM.toolmanager.model.ProjectionCheckpoint;
import STCSM.toolmanager.model.ProjectionDeadLetter;
import STCSM.toolmanager.repository.ProjectionCheckpointRepository;
import STCSM.toolmanager.repository.ProjectionDeadLetterRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * T5 - Resiliencia de Pipelines e Isolamento via DLQ (valida [D6]).
 *
 * <p>Usa as classes reais ProjectionTx e ProjectionRunner (so os dois repositorios JPA
 * sao mockados, tal como em ProjectionTxTest) com um EventLog em memoria contendo um
 * evento "envenenado" no meio de um lote de eventos saudaveis. Mede o throughput
 * (eventos/segundo) do handler ANTES do evento envenenado e DEPOIS de este ser
 * isolado na dead-letter queue, para confirmar que o throughput global recupera para
 * perto de 100% assim que o erro e isolado.
 */
@ExtendWith(MockitoExtension.class)
class T5_DeadLetterThroughputTest {

    private static final String NAME = "inventory";
    private static final int HEALTHY_BEFORE = 200;
    private static final int HEALTHY_AFTER = 200;
    private static final long POISON_ID = HEALTHY_BEFORE + 1;

    @Mock
    private ProjectionCheckpointRepository checkpointRepository;
    @Mock
    private ProjectionDeadLetterRepository deadLetterRepository;

    private static class InMemoryLog implements EventLog {
        private final List<LoggedEvent> events = new ArrayList<>();

        InMemoryLog() {
            long id = 1;
            for (int i = 0; i < HEALTHY_BEFORE; i++) {
                events.add(new LoggedEvent(id++, "ToolWithdrawnEvent", "{\"ok\":true}"));
            }
            events.add(new LoggedEvent(id++, "ToolWithdrawnEvent", "POISON"));
            for (int i = 0; i < HEALTHY_AFTER; i++) {
                events.add(new LoggedEvent(id++, "ToolWithdrawnEvent", "{\"ok\":true}"));
            }
        }

        @Override
        public Optional<LoggedEvent> findFirstAfter(long afterId) {
            return events.stream().filter(e -> e.id() > afterId).findFirst();
        }

        @Override
        public long maxId() {
            return events.size();
        }
    }

    private static class RecordingHandler implements EventHandler {
        final List<Long> processedAtNanos = new ArrayList<>();
        final AtomicInteger poisonHits = new AtomicInteger();

        @Override
        public void handle(String eventType, String payload) {
            if ("POISON".equals(payload)) {
                poisonHits.incrementAndGet();
                throw new RuntimeException("malformed payload");
            }
            processedAtNanos.add(System.nanoTime());
        }
    }

    private static double eventsPerSecond(int count, long elapsedNanos) {
        if (elapsedNanos <= 0) return Double.POSITIVE_INFINITY;
        return count / (elapsedNanos / 1_000_000_000.0);
    }

    @Test
    void healthyThroughputRecoversAfterPoisonEventIsDeadLettered() {
        ProjectionCheckpoint cp = new ProjectionCheckpoint(NAME, 0);
        when(checkpointRepository.lockForProcessing(NAME)).thenReturn(Optional.of(cp));
        when(checkpointRepository.findById(NAME)).thenReturn(Optional.of(cp));

        InMemoryLog log = new InMemoryLog();
        RecordingHandler handler = new RecordingHandler();
        ProjectionTx tx = new ProjectionTx(checkpointRepository, deadLetterRepository);
        ProjectionRunner runner = new ProjectionRunner(tx);

        long phase1Start = System.nanoTime();
        boolean applied = runner.drain(NAME, log, handler, HEALTHY_BEFORE + 10);
        long phase1Elapsed = System.nanoTime() - phase1Start;

        assertTrue(applied);
        assertEquals(HEALTHY_BEFORE, handler.processedAtNanos.size());
        assertEquals(1, cp.getFailureCount(), "1st failed attempt on the poison event");
        double throughputBefore = eventsPerSecond(HEALTHY_BEFORE, phase1Elapsed);

        for (int attempt = 2; attempt <= ProjectionTx.MAX_ATTEMPTS; attempt++) {
            boolean appliedRetry = runner.drain(NAME, log, handler, 10);
            assertTrue(!appliedRetry, "no healthy event should be processed while blocked on the poison event");
        }

        verify(deadLetterRepository, times(1)).save(any(ProjectionDeadLetter.class));
        assertEquals(POISON_ID, cp.getLastEventId());
        assertEquals(0, cp.getFailureCount());
        assertEquals(ProjectionTx.MAX_ATTEMPTS, handler.poisonHits.get());

        long phase2Start = System.nanoTime();
        boolean appliedAfter = runner.drain(NAME, log, handler, HEALTHY_AFTER + 10);
        long phase2Elapsed = System.nanoTime() - phase2Start;

        assertTrue(appliedAfter);
        assertEquals(HEALTHY_BEFORE + HEALTHY_AFTER, handler.processedAtNanos.size());
        double throughputAfter = eventsPerSecond(HEALTHY_AFTER, phase2Elapsed);

        double recoveryRatio = throughputAfter / throughputBefore;
        System.out.printf("[T5] throughput antes=%.1f evt/s | depois=%.1f evt/s | recuperacao=%.1f%%%n",
                throughputBefore, throughputAfter, recoveryRatio * 100);

        assertTrue(recoveryRatio > 0.5,
                "throughput after isolation should not be materially worse than before it");
    }
}
