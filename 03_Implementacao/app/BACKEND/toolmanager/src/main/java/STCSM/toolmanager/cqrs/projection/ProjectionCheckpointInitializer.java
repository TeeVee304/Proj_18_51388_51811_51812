package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.model.ProjectionCheckpoint;
import STCSM.toolmanager.repository.ProjectionCheckpointRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Component responsible for ensuring that all projection checkpoints exist at application startup.
 */
@Component
@Order(200)
public class ProjectionCheckpointInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProjectionCheckpointInitializer.class);

    private final ProjectionCheckpointRepository checkpointRepository;
    private final DomainEventLog domainEventLog;
    private final OutboxEventLog outboxEventLog;

    /**
     * Constructs a new ProjectionCheckpointInitializer.
     *
     * @param checkpointRepository the repository for managing projection checkpoints
     * @param domainEventLog       the event log for domain events
     * @param outboxEventLog       the event log for outbox events
     */
    public ProjectionCheckpointInitializer(ProjectionCheckpointRepository checkpointRepository,
                                           DomainEventLog domainEventLog,
                                           OutboxEventLog outboxEventLog) {
        this.checkpointRepository = checkpointRepository;
        this.domainEventLog = domainEventLog;
        this.outboxEventLog = outboxEventLog;
    }

    /**
     * Executes the initialization of projection checkpoints on application startup.
     *
     * @param args the application arguments
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensure(InventoryProjectionDispatcher.PROJECTION, domainEventLog.maxId());
        ensure(AuditProjectionDispatcher.PROJECTION, outboxEventLog.maxId());
    }

    /**
     * Ensures that a checkpoint exists for a given projection, creating one if necessary.
     *
     * @param name    the projection name
     * @param startAt the event ID to start at if creating a new checkpoint
     */
    private void ensure(String name, long startAt) {
        if (!checkpointRepository.existsById(name)) {
            checkpointRepository.save(new ProjectionCheckpoint(name, startAt));
            log.info("Initialized projection checkpoint '{}' at event id {}.", name, startAt);
        }
    }
}
