package STCSM.toolmanager.controller;

import STCSM.toolmanager.cqrs.projection.AuditProjectionDispatcher;
import STCSM.toolmanager.cqrs.projection.DomainEventLog;
import STCSM.toolmanager.cqrs.projection.EventLog;
import STCSM.toolmanager.cqrs.projection.InventoryProjectionDispatcher;
import STCSM.toolmanager.cqrs.projection.OutboxEventLog;
import STCSM.toolmanager.cqrs.projection.ProjectionRebuildService;
import STCSM.toolmanager.cqrs.projection.ProjectionRebuildService.RebuildResult;
import STCSM.toolmanager.gate.GateSyncService;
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
 * Controller responsible for administrative operations regarding CQRS projections.
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final ProjectionRebuildService rebuildService;
    private final ProjectionCheckpointRepository checkpointRepository;
    private final DomainEventLog domainEventLog;
    private final OutboxEventLog outboxEventLog;
    private final GateSyncService gateSyncService;

    /**
     * Constructs the admin controller with necessary services and event logs.
     *
     * @param rebuildService the service managing projection rebuilds
     * @param checkpointRepository the repository tracking projection state
     * @param domainEventLog the domain event log
     * @param outboxEventLog the outbox event log
     */
    public AdminController(ProjectionRebuildService rebuildService,
                           ProjectionCheckpointRepository checkpointRepository,
                           DomainEventLog domainEventLog,
                           OutboxEventLog outboxEventLog,
                           GateSyncService gateSyncService) {
        this.rebuildService = rebuildService;
        this.checkpointRepository = checkpointRepository;
        this.domainEventLog = domainEventLog;
        this.outboxEventLog = outboxEventLog;
        this.gateSyncService = gateSyncService;
    }

    /**
     * Resynchronizes the gate state.
     * Accessible only by ADMIN role.
     *
     * @return ResponseEntity with a success message
     */
    @PostMapping("/gate/resync")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> resyncGate() {
        gateSyncService.syncAll();
        return ResponseEntity.accepted().body("Gate full snapshot pushed.");
    }

    
    /**
     * Rebuilds CQRS projections from event logs.
     *
     * @return ResponseEntity containing rebuild results
     */
    @PostMapping("/projections/rebuild")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RebuildResult> rebuildProjections() {
        return ResponseEntity.ok(rebuildService.rebuild());
    }

    
    /**
     * Retrieves the synchronization status of system projections.
     *
     * @return list of projection statuses
     */
    @GetMapping("/projections/status")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProjectionStatus> projectionStatus() {
        return List.of(
                statusOf(InventoryProjectionDispatcher.PROJECTION, domainEventLog),
                statusOf(AuditProjectionDispatcher.PROJECTION, outboxEventLog)
        );
    }

    /**
     * Computes the synchronization status of a specific projection.
     *
     * @param name the projection identifier
     * @param log the event log associated with the projection
     * @return the computed projection status
     */
    private ProjectionStatus statusOf(String name, EventLog log) {
        ProjectionCheckpoint cp = checkpointRepository.findById(name).orElse(null);
        long last = cp != null ? cp.getLastEventId() : 0L;
        int failures = cp != null ? cp.getFailureCount() : 0;
        long max = log.maxId();
        return new ProjectionStatus(name, last, max, Math.max(0, max - last), failures);
    }

    
    /**
     * Represents the synchronization state of a projection.
     */
    public record ProjectionStatus(String name, long lastEventId, long logMaxId, long lag, int failureCount) {}
}
