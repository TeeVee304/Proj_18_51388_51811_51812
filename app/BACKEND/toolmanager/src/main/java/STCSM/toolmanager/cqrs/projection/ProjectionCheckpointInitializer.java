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
 * Creates the projection checkpoints on first startup.
 * <p>
 * New checkpoints are initialized to the <b>current max id</b> of their source
 * log, so deploying the checkpointed subscribers onto an already-populated read
 * model does not replay the entire history. A fresh/empty database simply starts
 * at 0. To guarantee correctness against a read model that may have drifted
 * under the old async mechanism, run {@code POST /admin/projections/rebuild}
 * once after deploying.
 * <p>
 * Runs after {@code EventStoreBackfill} (which seeds genesis events) so the
 * inventory checkpoint accounts for those rows.
 */
@Component
@Order(200)
public class ProjectionCheckpointInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProjectionCheckpointInitializer.class);

    private final ProjectionCheckpointRepository checkpointRepository;
    private final DomainEventLog domainEventLog;
    private final OutboxEventLog outboxEventLog;

    public ProjectionCheckpointInitializer(ProjectionCheckpointRepository checkpointRepository,
                                           DomainEventLog domainEventLog,
                                           OutboxEventLog outboxEventLog) {
        this.checkpointRepository = checkpointRepository;
        this.domainEventLog = domainEventLog;
        this.outboxEventLog = outboxEventLog;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensure(InventoryProjectionDispatcher.PROJECTION, domainEventLog.maxId());
        ensure(AuditProjectionDispatcher.PROJECTION, outboxEventLog.maxId());
    }

    private void ensure(String name, long startAt) {
        if (!checkpointRepository.existsById(name)) {
            checkpointRepository.save(new ProjectionCheckpoint(name, startAt));
            log.info("Initialized projection checkpoint '{}' at event id {}.", name, startAt);
        }
    }
}
