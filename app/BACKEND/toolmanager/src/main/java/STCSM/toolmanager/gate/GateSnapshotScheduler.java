package STCSM.toolmanager.gate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Order(300)
public class GateSnapshotScheduler implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(GateSnapshotScheduler.class);

    private final GateSyncService gateSyncService;
    private final boolean enabled;

    public GateSnapshotScheduler(GateSyncService gateSyncService,
                                 @Value("${gate.sync.enabled:true}") boolean enabled) {
        this.gateSyncService = gateSyncService;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (enabled) {
            log.info("Pushing initial gate snapshot on startup.");
            gateSyncService.syncAll();
        }
    }

    @Scheduled(
            initialDelayString = "${gate.sync.snapshot-ms:300000}",
            fixedDelayString = "${gate.sync.snapshot-ms:300000}")
    public void periodicSnapshot() {
        if (enabled) {
            gateSyncService.syncAll();
        }
    }
}
