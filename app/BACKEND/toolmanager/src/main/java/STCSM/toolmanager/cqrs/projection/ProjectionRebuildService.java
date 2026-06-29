package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.model.DomainEvent;
import STCSM.toolmanager.model.ProjectionCheckpoint;
import STCSM.toolmanager.repository.EventStoreRepository;
import STCSM.toolmanager.repository.LoanRepository;
import STCSM.toolmanager.repository.ProjectionCheckpointRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service responsible for rebuilding read models by replaying all historical events.
 */
@Service
public class ProjectionRebuildService {

    private static final Logger log = LoggerFactory.getLogger(ProjectionRebuildService.class);

    private final EventStoreRepository eventStore;
    private final ToolEventDispatcher toolEventDispatcher;
    private final LoanRepository loanRepository;
    private final ProjectionCheckpointRepository checkpointRepository;

    /**
     * Constructs a new ProjectionRebuildService.
     *
     * @param eventStore           the repository to read past domain events
     * @param toolEventDispatcher  the dispatcher to process tool-related events
     * @param loanRepository       the repository for loan read models
     * @param checkpointRepository the repository for managing projection checkpoints
     */
    public ProjectionRebuildService(EventStoreRepository eventStore,
                                    ToolEventDispatcher toolEventDispatcher,
                                    LoanRepository loanRepository,
                                    ProjectionCheckpointRepository checkpointRepository) {
        this.eventStore = eventStore;
        this.toolEventDispatcher = toolEventDispatcher;
        this.loanRepository = loanRepository;
        this.checkpointRepository = checkpointRepository;
    }

    /**
     * Rebuilds the read model by wiping existing records and replaying the event store.
     *
     * @return a result object containing the number of events replayed and the final checkpoint
     */
    @Transactional
    public RebuildResult rebuild() {
        log.warn("Projection rebuild started: wiping loan read model and replaying event store.");
        loanRepository.deleteAllInBatch();

        List<DomainEvent> all = eventStore.findAllByOrderByIdAsc();
        long lastId = 0;
        for (DomainEvent de : all) {
            toolEventDispatcher.handle(de.getEventType(), de.getPayload());
            lastId = de.getId();
        }

        
        ProjectionCheckpoint cp = checkpointRepository.findById(InventoryProjectionDispatcher.PROJECTION)
                .orElseGet(() -> new ProjectionCheckpoint(InventoryProjectionDispatcher.PROJECTION, 0));
        cp.setLastEventId(lastId);
        cp.setFailureCount(0);
        cp.setUpdatedAt(LocalDateTime.now());
        checkpointRepository.save(cp);

        log.warn("Projection rebuild finished: {} events replayed, checkpoint set to {}.", all.size(), lastId);
        return new RebuildResult(all.size(), lastId);
    }

    /**
     * Record containing the result of a projection rebuild operation.
     *
     * @param eventsReplayed the total number of events applied
     * @param checkpoint     the final event ID checkpoint
     */
    public record RebuildResult(long eventsReplayed, long checkpoint) {}
}
