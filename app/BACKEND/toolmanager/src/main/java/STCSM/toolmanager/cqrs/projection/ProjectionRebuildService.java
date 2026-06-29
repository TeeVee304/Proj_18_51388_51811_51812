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
 * Rebuilds the inventory read model by replaying the entire Event Store through
 * the same {@link ToolEventDispatcher} that the live subscriber uses — so a
 * rebuilt read model is identical to the live-projected one.
 * <p>
 * After replaying, it fast-forwards the live projection's checkpoint to the last
 * replayed id, so the {@code InventoryProjectionDispatcher} resumes exactly
 * where the rebuild ended instead of reprocessing history.
 */
@Service
public class ProjectionRebuildService {

    private static final Logger log = LoggerFactory.getLogger(ProjectionRebuildService.class);

    private final EventStoreRepository eventStore;
    private final ToolEventDispatcher toolEventDispatcher;
    private final LoanRepository loanRepository;
    private final ProjectionCheckpointRepository checkpointRepository;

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
     * Wipes and rebuilds the inventory read model from the full event history,
     * then realigns the live checkpoint.
     *
     * @return A summary of how many events were read and the new checkpoint.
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

        // Fast-forward the live subscriber so it resumes after the replayed range.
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
     * Summary of a rebuild run.
     *
     * @param eventsReplayed Total events scanned from the store and dispatched.
     * @param checkpoint     The id the live checkpoint was set to.
     */
    public record RebuildResult(long eventsReplayed, long checkpoint) {}
}
