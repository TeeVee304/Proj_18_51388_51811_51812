package STCSM.toolmanager.service;

import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.repository.CabinetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service encapsulating business rules for monitoring cabinet health.
 * Regularly checks for active heartbeats and updates cabinet network status.
 */
@Service
public class HeartbeatService {

    private static final Logger log = LoggerFactory.getLogger(HeartbeatService.class);
    private final CabinetRepository cabinetRepository;

    public HeartbeatService(CabinetRepository cabinetRepository) {
        this.cabinetRepository = cabinetRepository;
    }

    /**
     * Periodically checks the heartbeat of all cabinets.
     * Marks cabinets as offline if they miss the heartbeat threshold.
     */
    @Scheduled(fixedRate = 10000)
    public void checkCabinetStatus() {
        LocalDateTime threshold = LocalDateTime.now().minusSeconds(30);
        List<Cabinet> cabinets = cabinetRepository.findAll();

        for (Cabinet cabinet : cabinets) {
            /**
             * Suspended cabinets (UC05 bypass) are intentionally out of normal
             * monitoring — skip them so they don't flip to OFFLINE and trigger
             * alerts while a supervisor has them in bypass.
             */
            if (cabinet.isSuspended()) {
                continue;
            }
            /**
             * Evaluates only cabinets currently marked as online
             */
            if (cabinet.getNetworkStatus() == Cabinet.NetworkStatus.ONLINE) {
                if (cabinet.getLastHeartbeat() == null || cabinet.getLastHeartbeat().isBefore(threshold)) {
                    cabinet.setNetworkStatus(Cabinet.NetworkStatus.OFFLINE);
                    cabinetRepository.save(cabinet);
                    log.warn("Cabinet {} marked as OFFLINE (No heartbeat since {})",
                            cabinet.getId(), cabinet.getLastHeartbeat());
                }
            }
        }
    }
}