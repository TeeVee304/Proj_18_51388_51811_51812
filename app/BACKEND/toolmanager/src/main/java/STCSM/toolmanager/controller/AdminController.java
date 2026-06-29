package STCSM.toolmanager.controller;

import STCSM.toolmanager.cqrs.projection.AuditProjectionDispatcher;
import STCSM.toolmanager.cqrs.projection.DomainEventLog;
import STCSM.toolmanager.cqrs.projection.EventLog;
import STCSM.toolmanager.cqrs.projection.InventoryProjectionDispatcher;
import STCSM.toolmanager.cqrs.projection.OutboxEventLog;
import STCSM.toolmanager.cqrs.projection.ProjectionRebuildService;
import STCSM.toolmanager.cqrs.projection.ProjectionRebuildService.RebuildResult;
import STCSM.toolmanager.model.ProjectionCheckpoint;
import STCSM.toolmanager.repository.ProjectionCheckpointRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administrative operations endpoint (projection ops, restricted to ADMIN).
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final ProjectionRebuildService rebuildService;
    private final ProjectionCheckpointRepository checkpointRepository;
    private final DomainEventLog domainEventLog;
    private final OutboxEventLog outboxEventLog;

    public AdminController(ProjectionRebuildService rebuildService,
                           ProjectionCheckpointRepository checkpointRepository,
                           DomainEventLog domainEventLog,
                           OutboxEventLog outboxEventLog) {
        this.rebuildService = rebuildService;
        this.checkpointRepository = checkpointRepository;
        this.domainEventLog = domainEventLog;
        this.outboxEventLog = outboxEventLog;
    }

    /**
     * Rebuilds the inventory read model by replaying the entire Event Store.
     * Doubles as the operational proof that the Event Store is the source of truth.
     *
     * @return The rebuild summary.
     */
    @PostMapping("/projections/rebuild")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RebuildResult> rebuildProjections() {
        return ResponseEntity.ok(rebuildService.rebuild());
    }

    /**
     * Reports each projection's checkpoint position and lag behind its source
     * log, so staleness and stuck subscribers are observable.
     *
     * @return Per-projection status.
     */
    @GetMapping("/projections/status")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProjectionStatus> projectionStatus() {
        return List.of(
                statusOf(InventoryProjectionDispatcher.PROJECTION, domainEventLog),
                statusOf(AuditProjectionDispatcher.PROJECTION, outboxEventLog)
        );
    }

    private ProjectionStatus statusOf(String name, EventLog log) {
        ProjectionCheckpoint cp = checkpointRepository.findById(name).orElse(null);
        long last = cp != null ? cp.getLastEventId() : 0L;
        int failures = cp != null ? cp.getFailureCount() : 0;
        long max = log.maxId();
        return new ProjectionStatus(name, last, max, Math.max(0, max - last), failures);
    }

    /**
     * @param name         Projection name.
     * @param lastEventId  Last applied global id.
     * @param logMaxId     Highest id currently in the source log.
     * @param lag          Number of unprocessed events.
     * @param failureCount Consecutive failures on the current head event.
     */
    public record ProjectionStatus(String name, long lastEventId, long logMaxId, long lag, int failureCount) {}
}
