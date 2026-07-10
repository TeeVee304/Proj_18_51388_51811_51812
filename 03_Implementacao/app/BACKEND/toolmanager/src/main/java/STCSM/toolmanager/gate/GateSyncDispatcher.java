package STCSM.toolmanager.gate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class GateSyncDispatcher {

    private final GateSyncQueue queue;
    private final GateSyncService gateSyncService;
    private final boolean enabled;

    public GateSyncDispatcher(GateSyncQueue queue,
                              GateSyncService gateSyncService,
                              @Value("${gate.sync.enabled:true}") boolean enabled) {
        this.queue = queue;
        this.gateSyncService = gateSyncService;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelayString = "${gate.sync.flush-ms:1000}")
    public void flush() {
        if (!enabled) {
            return;
        }
        Set<String> technicianIds = queue.drain();
        for (String technicianId : technicianIds) {
            boolean ok = gateSyncService.syncTechnician(technicianId);
            if (!ok) {
                queue.markDirty(technicianId);
            }
        }
    }
}
