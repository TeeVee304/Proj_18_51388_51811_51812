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
 * Serviço de monitorização do estado de conetividade dos armários (Heartbeat Monitor).
 * Integra mecanismos de resiliência e deteção de partições de rede.
 */
@Service
public class CabinetMonitorService {

    private static final Logger log = LoggerFactory.getLogger(CabinetMonitorService.class);
    private final CabinetRepository cabinetRepository;

    /**
     * Instancia o serviço de monitorização.
     *
     * @param cabinetRepository Repositório de acesso aos dados dos armários.
     */
    public CabinetMonitorService(CabinetRepository cabinetRepository) {
        this.cabinetRepository = cabinetRepository;
    }

    /**
     * Valida periodicamente o estado de ligação dos armários registados.
     * <p>
     * Executa a cada 10 segundos. Altera o estado de rede para {@code OFFLINE} caso
     * o último pulso (heartbeat) registado seja anterior à margem de tolerância (15 segundos).
     */
    @Scheduled(fixedRate = 10000)
    public void checkCabinetStatus() {
        LocalDateTime threshold = LocalDateTime.now().minusSeconds(15);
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
