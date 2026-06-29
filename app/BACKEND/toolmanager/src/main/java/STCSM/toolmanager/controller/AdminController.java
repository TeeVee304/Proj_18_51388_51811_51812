package STCSM.toolmanager.controller;

import STCSM.toolmanager.cqrs.projection.ProjectionRebuildService;
import STCSM.toolmanager.cqrs.projection.ProjectionRebuildService.RebuildResult;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrative operations endpoint.
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final ProjectionRebuildService rebuildService;

    public AdminController(ProjectionRebuildService rebuildService) {
        this.rebuildService = rebuildService;
    }

    /**
     * Rebuilds the inventory read model by replaying the entire Event Store.
     * Restricted to administrators. Doubles as the operational proof that the
     * Event Store is the system's source of truth.
     *
     * @return The rebuild summary.
     */
    @PostMapping("/projections/rebuild")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RebuildResult> rebuildProjections() {
        return ResponseEntity.ok(rebuildService.rebuild());
    }
}
