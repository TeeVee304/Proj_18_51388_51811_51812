package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.model.ProjectionCheckpoint;
import STCSM.toolmanager.model.ProjectionDeadLetter;
import STCSM.toolmanager.repository.ProjectionCheckpointRepository;
import STCSM.toolmanager.repository.ProjectionDeadLetterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Transactional unit of work for the projection runtime.
 * <p>
 * Kept in a dedicated bean (separate from {@link ProjectionRunner}) so that
 * Spring's transactional proxy actually applies — these methods are invoked
 * across the bean boundary, never via self-invocation.
 * <p>
 * The core invariant of the whole point-2 fix lives here: applying an event and
 * advancing the checkpoint happen in the <b>same transaction</b>. A handler
 * failure rolls both back, leaving the cursor untouched, so nothing is ever
 * half-projected and a crash simply re-reads from the last good checkpoint.
 */
@Component
public class ProjectionTx {

    private static final Logger log = LoggerFactory.getLogger(ProjectionTx.class);

    /** Attempts on the head event before it is dead-lettered and skipped. */
    public static final int MAX_ATTEMPTS = 5;

    /** Result of attempting to apply the next event. */
    public enum Outcome {
        /** One event was applied and the checkpoint advanced. */
        PROCESSED,
        /** The log is caught up; nothing to do. */
        IDLE,
        /** Another processor holds this projection's checkpoint. */
        BUSY
    }

    private final ProjectionCheckpointRepository checkpointRepository;
    private final ProjectionDeadLetterRepository deadLetterRepository;

    public ProjectionTx(ProjectionCheckpointRepository checkpointRepository,
                        ProjectionDeadLetterRepository deadLetterRepository) {
        this.checkpointRepository = checkpointRepository;
        this.deadLetterRepository = deadLetterRepository;
    }

    /**
     * Applies the next event after the projection's checkpoint and advances it,
     * atomically.
     *
     * @param name    Projection name.
     * @param eventLog Ordered source log to read from.
     * @param handler Idempotent apply logic.
     * @return The outcome of the attempt.
     * @throws ProjectionHandlerException if the handler fails (rolls back).
     */
    @Transactional
    public Outcome applyNext(String name, EventLog eventLog, EventHandler handler) {
        ProjectionCheckpoint cp = checkpointRepository.lockForProcessing(name).orElse(null);
        if (cp == null) {
            return Outcome.BUSY;
        }

        Optional<EventLog.LoggedEvent> next = eventLog.findFirstAfter(cp.getLastEventId());
        if (next.isEmpty()) {
            return Outcome.IDLE;
        }

        EventLog.LoggedEvent event = next.get();
        try {
            handler.handle(event.eventType(), event.payload());
        } catch (RuntimeException ex) {
            // Propagate to roll back any partial apply; the cursor stays put.
            throw new ProjectionHandlerException(event, ex);
        }

        cp.setLastEventId(event.id());
        cp.setFailureCount(0);
        cp.setUpdatedAt(LocalDateTime.now());
        checkpointRepository.save(cp);
        return Outcome.PROCESSED;
    }

    /**
     * Records a failed apply in its own transaction (so the bookkeeping survives
     * the rollback of {@link #applyNext}). After {@link #MAX_ATTEMPTS} the event
     * is dead-lettered and the cursor advanced past it so the projection is not
     * blocked forever by a single poison event.
     *
     * @param name  Projection name.
     * @param event The offending event.
     * @param error A short description of the failure.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String name, EventLog.LoggedEvent event, String error) {
        ProjectionCheckpoint cp = checkpointRepository.findById(name).orElseThrow();
        int attempts = cp.getFailureCount() + 1;

        if (attempts >= MAX_ATTEMPTS) {
            deadLetterRepository.save(new ProjectionDeadLetter(name, event.id(), event.eventType(), error));
            cp.setLastEventId(event.id());
            cp.setFailureCount(0);
            log.error("Projection '{}' dead-lettered event id={} type={} after {} attempts: {}",
                    name, event.id(), event.eventType(), MAX_ATTEMPTS, error);
        } else {
            cp.setFailureCount(attempts);
            log.warn("Projection '{}' failed on event id={} (attempt {}/{}): {}",
                    name, event.id(), attempts, MAX_ATTEMPTS, error);
        }
        cp.setUpdatedAt(LocalDateTime.now());
        checkpointRepository.save(cp);
    }
}
