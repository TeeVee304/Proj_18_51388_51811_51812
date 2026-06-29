package STCSM.toolmanager.cqrs.projection;

import org.springframework.stereotype.Component;

/**
 * Non-transactional orchestrator that drains an {@link EventLog} into a read
 * model through {@link ProjectionTx}.
 * <p>
 * It applies events one transaction at a time (preserving strict ordering),
 * stops the line on the first failing event so ordering is never violated, and
 * delegates retry/dead-letter bookkeeping to a separate transaction.
 */
@Component
public class ProjectionRunner {

    private final ProjectionTx tx;

    public ProjectionRunner(ProjectionTx tx) {
        this.tx = tx;
    }

    /**
     * Drains up to {@code maxBatch} events for the named projection.
     *
     * @param name     Projection name.
     * @param eventLog Source log.
     * @param handler  Idempotent apply logic.
     * @param maxBatch Maximum events to process this invocation (bounds latency
     *                 spikes and keeps each poll predictable).
     * @return {@code true} if at least one event was applied (used to trigger a
     *         single post-batch notification).
     */
    public boolean drain(String name, EventLog eventLog, EventHandler handler, int maxBatch) {
        boolean applied = false;
        for (int i = 0; i < maxBatch; i++) {
            ProjectionTx.Outcome outcome;
            try {
                outcome = tx.applyNext(name, eventLog, handler);
            } catch (ProjectionHandlerException ex) {
                // The apply rolled back; record the failure out-of-band and stop
                // the line so the failing event is retried before any later one.
                tx.recordFailure(name, ex.getEvent(), describe(ex.getCause()));
                break;
            }

            if (outcome == ProjectionTx.Outcome.PROCESSED) {
                applied = true;
                continue;
            }
            break; // IDLE (caught up) or BUSY (held by another processor)
        }
        return applied;
    }

    private static String describe(Throwable cause) {
        if (cause == null) {
            return "unknown error";
        }
        return cause.getClass().getSimpleName() + ": " + cause.getMessage();
    }
}
