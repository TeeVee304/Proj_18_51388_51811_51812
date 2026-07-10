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
 * Transactional boundary service for processing a single projection event
 * and managing its associated checkpoint or failure state.
 */
@Component
public class ProjectionTx {

    private static final Logger log = LoggerFactory.getLogger(ProjectionTx.class);

    /**
     * The maximum number of retry attempts for processing an event before dead-lettering.
     */
    public static final int MAX_ATTEMPTS = 5;

    /**
     * Represents the outcome of applying the next event.
     */
    public enum Outcome {
        /**
         * The event was successfully processed.
         */
        PROCESSED,
        
        /**
         * The projection is idle (no new events available).
         */
        IDLE,
        
        /**
         * The projection checkpoint is locked by another process.
         */
        BUSY
    }

    private final ProjectionCheckpointRepository checkpointRepository;
    private final ProjectionDeadLetterRepository deadLetterRepository;

    /**
     * Constructs a new ProjectionTx.
     *
     * @param checkpointRepository the repository for managing projection checkpoints
     * @param deadLetterRepository the repository for recording dead-letter events
     */
    public ProjectionTx(ProjectionCheckpointRepository checkpointRepository,
                        ProjectionDeadLetterRepository deadLetterRepository) {
        this.checkpointRepository = checkpointRepository;
        this.deadLetterRepository = deadLetterRepository;
    }

    /**
     * Attempts to apply the next available event for a projection within a transaction.
     *
     * @param name     the projection name
     * @param eventLog the event log source
     * @param handler  the handler to process the event
     * @return the outcome of the attempt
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
            
            throw new ProjectionHandlerException(event, ex);
        }

        cp.setLastEventId(event.id());
        cp.setFailureCount(0);
        cp.setUpdatedAt(LocalDateTime.now());
        checkpointRepository.save(cp);
        return Outcome.PROCESSED;
    }

    /**
     * Records a failure encountered while processing an event, updating the failure count
     * or moving the event to a dead letter queue if retries are exhausted.
     *
     * @param name  the projection name
     * @param event the event that failed
     * @param error the description of the error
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
