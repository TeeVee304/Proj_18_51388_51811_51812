package STCSM.toolmanager.service;

import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.repository.CabinetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CabinetMonitorService {

    private static final Logger log = LoggerFactory.getLogger(CabinetMonitorService.class);
    private final CabinetRepository cabinetRepository;

    public CabinetMonitorService(CabinetRepository cabinetRepository) {
        this.cabinetRepository = cabinetRepository;
    }

    // Runs every 10 seconds
    @Scheduled(fixedRate = 10000)
    public void checkCabinetStatus() {
        LocalDateTime threshold = LocalDateTime.now().minusSeconds(30);
        List<Cabinet> cabinets = cabinetRepository.findAll();
        
        for (Cabinet cabinet : cabinets) {
            // Only update if it's currently online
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
