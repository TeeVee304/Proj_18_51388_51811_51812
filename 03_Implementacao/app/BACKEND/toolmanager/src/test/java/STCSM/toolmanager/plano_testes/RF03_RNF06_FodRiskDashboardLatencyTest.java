package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.ToolRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RF03 (Avaliar Risco FOD) + RNF06 (Propagacao no Dashboard &lt;2s).
 *
 * <p>RF03: "Calcular o saldo do armario a cada evento de encerramento de porta.
 * Ferramentas nao devolvidas no mesmo ciclo sao automaticamente transitadas para o
 * estado de alocacao ativa ('Em Uso')." Exercita o endpoint real {@code POST
 * /cabinets/{id}/events/close} (o mesmo usado pelo Cabinet Simulator), atraves do
 * CommandHandler/ToolAggregate/ToolCommandExecutor reais - sem mocks.
 *
 * <p>RNF06: "a propagacao entre a deteccao de anomalia (FOD) na periferia, a
 * atualizacao do Read Model e a sinalizacao assincrona no Dashboard web deve ocorrer
 * em menos de 2 segundos." A app usa WebSocket/STOMP (WebSocketConfig, topico
 * /topic/updates) para avisar o dashboard, mas esse aviso e disparado pelo mesmo
 * ciclo @Scheduled que atualiza o Read Model (InventoryProjectionDispatcher.poll(),
 * 250ms) - ou seja, o momento em que o Tool no Read Model reflete o novo estado e o
 * mesmo instante em que o "ping" e enviado ao dashboard. Por isso medir o tempo ate o
 * Read Model convergir e uma medida direta e fiel da latencia de RNF06, sem precisar
 * de um cliente STOMP real (que so acrescentaria ruido de rede, nao logica nova).
 *
 * <p>NOTA DE AMBITO: o comando de fecho (ToolCommandExecutor.applyClose) reconstroi o
 * estado da ferramenta a partir do event store (EventSourcedToolRepository), nao a
 * partir da tabela de leitura "tool" - por isso cada ferramenta e primeiro registada
 * com um ToolRegisteredEvent real (appendGenesis), e so depois espelhada na tabela de
 * leitura para poder ser alocada a um armario, tal como aconteceria organicamente
 * assim que o projetor em background processasse esse mesmo evento.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RF03_RNF06_FodRiskDashboardLatencyTest {

    private static final long LATENCY_TARGET_MS = 2000;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CabinetRepository cabinetRepository;
    @Autowired
    private ToolRepository toolRepository;
    @Autowired
    private AllocationRepository allocationRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private EventSourcedToolRepository eventSourcedToolRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String technicianId;

    @BeforeAll
    void login() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"carlos.melo@tap.pt\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andReturn();

        String setCookie = result.getResponse().getHeader("Set-Cookie");
        Matcher m = Pattern.compile("stcsm_jwt=([^;]+)").matcher(setCookie == null ? "" : setCookie);
        if (!m.find()) {
            throw new IllegalStateException("Login did not return the expected stcsm_jwt cookie.");
        }
        adminToken = m.group(1);

        Employee tech = new Employee();
        tech.setId("RF03-TECH1");
        tech.setFirstName("Tecnico");
        tech.setLastName("RF03");
        tech.setUsername("rf03.tecnico@tap.pt");
        tech.setPassword(passwordEncoder.encode("Xy9!Zq2wLp"));
        tech.setRole(Employee.Role.TECHNICIAN);
        tech.setSuspended(false);
        tech.setMustChangePassword(false);
        employeeRepository.save(tech);
        technicianId = tech.getId();
    }

    private Cabinet createCabinet(String id) {
        Cabinet c = new Cabinet();
        c.setId(id);
        c.setLocation("Hangar 4");
        c.setMacAddress("AA:BB:CC:DD:EE:" + id.substring(Math.max(0, id.length() - 2)));
        c.setCapacity(10);
        c.setNetworkStatus(Cabinet.NetworkStatus.ONLINE);
        c.setSuspended(false);
        return cabinetRepository.save(c);
    }

    /**
     * Registers a tool via a real genesis event (so the event-sourced command
     * handler recognizes it) and mirrors it immediately into the read model so it
     * can be allocated to a cabinet, then allocates it.
     */
    private Tool registerAndAllocateTool(String id, Tool.ToolStatus initialStatus, Cabinet cabinet) {
        eventSourcedToolRepository.appendGenesis(
                new ToolRegisteredEvent(id, "Ferramenta " + id, initialStatus.name(), LocalDateTime.now()));

        Tool t = new Tool();
        t.setId(id);
        t.setDescription("Ferramenta " + id);
        t.setStatus(initialStatus);
        t.setLastUpdated(LocalDateTime.now());
        toolRepository.save(t);

        AllocationID allocId = new AllocationID();
        allocId.setToolId(id);
        allocId.setCabinetId(cabinet.getId());
        allocId.setEntryDate(LocalDateTime.now());
        Allocation a = new Allocation();
        a.setId(allocId);
        a.setTool(t);
        a.setCabinet(cabinet);
        allocationRepository.save(a);

        return t;
    }

    private String closeEventBody(String employeeId, String toolId, boolean present) {
        return String.format(
                "{\"employeeId\":\"%s\",\"tools\":[{\"toolId\":\"%s\",\"present\":%s}]}",
                employeeId, toolId, present);
    }

    @Test
    void toolKeptOnClose_becomesFodRisk_withinDashboardLatencyTarget() throws Exception {
        Cabinet cabinet = createCabinet("RF03-C1");
        registerAndAllocateTool("RF03-T1", Tool.ToolStatus.IN_CABINET, cabinet);

        long start = System.nanoTime();
        mockMvc.perform(post("/cabinets/{id}/events/close", cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(closeEventBody(technicianId, "RF03-T1", false)))
                .andExpect(status().isAccepted());

        long deadline = System.nanoTime() + 3_000_000_000L;
        Tool tool;
        do {
            Thread.sleep(20);
            tool = toolRepository.findById("RF03-T1").orElse(null);
        } while ((tool == null || tool.getStatus() != Tool.ToolStatus.IN_USE) && System.nanoTime() < deadline);

        long lagMs = (System.nanoTime() - start) / 1_000_000;
        System.out.println("[RF03/RNF06] ferramenta nao devolvida -> IN_USE em " + lagMs + "ms (alvo <2000ms)");

        assertNotNull(tool, "ferramenta deveria existir no read model");
        assertTrue(tool.getStatus() == Tool.ToolStatus.IN_USE,
                "RF03: ferramenta nao devolvida no fecho deveria transitar para IN_USE (risco FOD)");
        assertTrue(lagMs < LATENCY_TARGET_MS,
                "RNF06: propagacao ao read model/dashboard deveria ficar abaixo de 2000ms, foi " + lagMs + "ms");
    }

    @Test
    void toolReturnedOnClose_clearsFodRisk() throws Exception {
        Cabinet cabinet = createCabinet("RF03-C2");
        /**
         * Starts as IN_USE, simulating a tool already checked out from a prior cycle.
         */
        registerAndAllocateTool("RF03-T2", Tool.ToolStatus.IN_USE, cabinet);

        mockMvc.perform(post("/cabinets/{id}/events/close", cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(closeEventBody(technicianId, "RF03-T2", true)))
                .andExpect(status().isAccepted());

        long deadline = System.nanoTime() + 3_000_000_000L;
        Tool tool;
        do {
            Thread.sleep(20);
            tool = toolRepository.findById("RF03-T2").orElse(null);
        } while ((tool == null || tool.getStatus() != Tool.ToolStatus.IN_CABINET) && System.nanoTime() < deadline);

        assertNotNull(tool, "ferramenta deveria existir no read model");
        assertTrue(tool.getStatus() == Tool.ToolStatus.IN_CABINET,
                "RF03: ferramenta devolvida no fecho deveria voltar a IN_CABINET (sem risco FOD)");
    }
}