package STCSM.toolmanager.cqrs.projection;

import org.springframework.stereotype.Component;

/**
 * Service that orchestrates the draining of an event log in batches.
 */
@Component
public class ProjectionRunner {

    private final ProjectionTx tx;

    /**
     * Constructs a new ProjectionRunner.
     *
     * @param tx the transactional service for applying events and recording failures
     */
    public ProjectionRunner(ProjectionTx tx) {
        this.tx = tx;
    }

    /**
     * Drains up to a maximum batch size of events from the event log,
     * applying them via the specified handler.
     *
     * @param name     the name of the projection
     * @param eventLog the log source of events
     * @param handler  the handler for processing events
     * @param maxBatch the maximum number of events to process in one drain
     * @return true if at least one event was successfully processed, false otherwise
     */
    public boolean drain(String name, EventLog eventLog, EventHandler handler, int maxBatch) {
        boolean applied = false;
        for (int i = 0; i < maxBatch; i++) {
            ProjectionTx.Outcome outcome;
            try {
                outcome = tx.applyNext(name, eventLog, handler);
            } catch (ProjectionHandlerException ex) {
                
                
                tx.recordFailure(name, ex.getEvent(), describe(ex.getCause()));
                break;
            }

            if (outcome == ProjectionTx.Outcome.PROCESSED) {
                applied = true;
                continue;
            }
            break; 
        }
        return applied;
    }

    /**
     * Extracts a concise error description from an exception cause.
     *
     * @param cause the underlying throwable
     * @return a descriptive string
     */
    private static String describe(Throwable cause) {
        if (cause == null) {
            return "unknown error";
        }
        return cause.getClass().getSimpleName() + ": " + cause.getMessage();
    }
}
