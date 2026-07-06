package STCSM.toolmanager.gate;

import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.LoanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GateSyncService {

    private static final Logger log = LoggerFactory.getLogger(GateSyncService.class);

    private final EmployeeRepository employeeRepository;
    private final LoanRepository loanRepository;
    private final GateClient gateClient;

    public GateSyncService(EmployeeRepository employeeRepository,
                           LoanRepository loanRepository,
                           GateClient gateClient) {
        this.employeeRepository = employeeRepository;
        this.loanRepository = loanRepository;
        this.gateClient = gateClient;
    }

    @Transactional(readOnly = true)
    public boolean syncTechnician(String technicianId) {
        int pending = loanRepository.findOpenLoansByEmployeeId(technicianId).size();
        return gateClient.pushTechnician(technicianId, pending);
    }

    @Transactional(readOnly = true)
    public void syncAll() {
        int count = 0;
        for (Employee employee : employeeRepository.findByDeletedAtIsNull()) {
            int pending = loanRepository.findOpenLoansByEmployeeId(employee.getId()).size();
            gateClient.pushTechnician(employee.getId(), pending);
            count++;
        }
        log.info("Gate full snapshot pushed for {} employees.", count);
    }
}
