package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.ToolRepository;
import STCSM.toolmanager.security.JwtService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * UC04 - Forcar Transicao de Estado.
 *
 * <p>Exercita o endpoint real {@code PUT /tools/{id}/status}, autenticado via /auth/login
 * verdadeiro, contra o CommandHandler event-sourced real (ToolCommandExecutor.applyForceStatus
 * -> ToolAggregate.forceStatus -> ToolStatusForcedEvent -> InventoryProjector.applyForced),
 * sem mocks. Ferramentas sao registadas via evento genesis real (appendGenesis), tal como o
 * RF03_RNF06_FodRiskDashboardLatencyTest, para que o comando de override tenha um stream de
 * eventos real para carregar.
 *
 * <p>Tal como o endpoint de fecho de armario, este endpoint responde 202 Accepted (a escrita e
 * assincrona): o teste espera pela convergencia do read model fazendo polling, tal como o
 * RF03/RNF06 e o T2.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UC04_ForceStatusTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ToolRepository toolRepository;
    @Autowired
    private EventSourcedToolRepository eventSourcedToolRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;

    private String adminToken;
    private String technicianToken;
    private String supervisorToken;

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
        tech.setId("UC04-TECH1");
        tech.setFirstName("Tecnico");
        tech.setLastName("UC04");
        tech.setUsername("uc04.tecnico@tap.pt");
        tech.setPassword(passwordEncoder.encode("Xy9!Zq2wLp"));
        tech.setRole(Employee.Role.TECHNICIAN);
        tech.setSuspended(false);
        tech.setMustChangePassword(false);
        employeeRepository.save(tech);

        /**
         * Technician token is generated directly rather than via another /auth/login call, to
         * avoid consuming another attempt from the 5/min login rate limit (same rationale as
         * UC06_AssetManagementTest). We only need it to prove @PreAuthorize rejects it with 403.
         */
        technicianToken = jwtService.generateToken(tech.getUsername());

        Employee supervisor = new Employee();
        supervisor.setId("UC04-SUP1");
        supervisor.setFirstName("Supervisor");
        supervisor.setLastName("UC04");
        supervisor.setUsername("uc04.supervisor@tap.pt");
        supervisor.setPassword(passwordEncoder.encode("Xy9!Zq2wLp"));
        supervisor.setRole(Employee.Role.SUPERVISOR);
        supervisor.setSuspended(false);
        supervisor.setMustChangePassword(false);
        employeeRepository.save(supervisor);

        /**
         * Same rationale as the technician token above: generated directly to avoid burning
         * another /auth/login rate-limit attempt.
         */
        supervisorToken = jwtService.generateToken(supervisor.getUsername());
    }

    private void registerTool(String id, Tool.ToolStatus initialStatus) {
        eventSourcedToolRepository.appendGenesis(
                new ToolRegisteredEvent(id, "Ferramenta " + id, initialStatus.name(), LocalDateTime.now()));

        Tool t = new Tool();
        t.setId(id);
        t.setDescription("Ferramenta " + id);
        t.setStatus(initialStatus);
        t.setLastUpdated(LocalDateTime.now());
        toolRepository.save(t);
    }

    private String forceStatusBody(String newStatus, String reason) {
        return String.format("{\"newStatus\":\"%s\",\"reason\":\"%s\"}", newStatus, reason);
    }

    @Test
    void admin_canForceStatus_andReadModelConverges() throws Exception {
        registerTool("UC04-T1", Tool.ToolStatus.IN_CABINET);

        mockMvc.perform(put("/tools/{id}/status", "UC04-T1")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(forceStatusBody("MISSING", "Ferramenta confirmada como perdida apos busca fisica.")))
                .andExpect(status().isAccepted());

        long deadline = System.nanoTime() + 3_000_000_000L;
        Tool tool;
        do {
            Thread.sleep(20);
            tool = toolRepository.findById("UC04-T1").orElse(null);
        } while ((tool == null || tool.getStatus() != Tool.ToolStatus.MISSING) && System.nanoTime() < deadline);

        assertNotNull(tool, "ferramenta deveria existir no read model");
        assertEquals(Tool.ToolStatus.MISSING, tool.getStatus(),
                "UC04: o estado forcado pelo admin deveria convergir para MISSING no read model");
    }

    @Test
    void supervisor_canForceStatus_andReadModelConverges() throws Exception {
        registerTool("UC04-T5", Tool.ToolStatus.IN_CABINET);

        mockMvc.perform(put("/tools/{id}/status", "UC04-T5")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(forceStatusBody("IN_USE", "Reconciliacao manual pelo supervisor de turno.")))
                .andExpect(status().isAccepted());

        long deadline = System.nanoTime() + 3_000_000_000L;
        Tool tool;
        do {
            Thread.sleep(20);
            tool = toolRepository.findById("UC04-T5").orElse(null);
        } while ((tool == null || tool.getStatus() != Tool.ToolStatus.IN_USE) && System.nanoTime() < deadline);

        assertNotNull(tool, "ferramenta deveria existir no read model");
        assertEquals(Tool.ToolStatus.IN_USE, tool.getStatus(),
                "UC04: o estado forcado pelo supervisor deveria convergir para IN_USE no read model");
    }

    @Test
    void technician_cannotForceStatus_forbidden() throws Exception {
        registerTool("UC04-T2", Tool.ToolStatus.IN_CABINET);

        mockMvc.perform(put("/tools/{id}/status", "UC04-T2")
                        .header("Authorization", "Bearer " + technicianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(forceStatusBody("MISSING", "Tentativa nao autorizada.")))
                .andExpect(status().isForbidden());
    }

    @Test
    void forceStatus_onUnregisteredTool_returnsNotFound() throws Exception {
        mockMvc.perform(put("/tools/{id}/status", "UC04-NAO-EXISTE")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(forceStatusBody("MISSING", "Ferramenta inexistente.")))
                .andExpect(status().isNotFound());
    }

    @Test
    void forceStatus_withInvalidStatusValue_returnsBadRequest() throws Exception {
        registerTool("UC04-T3", Tool.ToolStatus.IN_CABINET);

        mockMvc.perform(put("/tools/{id}/status", "UC04-T3")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(forceStatusBody("NAO_E_UM_ESTADO_VALIDO", "Teste de validacao.")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void forceStatus_missingReason_returnsBadRequest() throws Exception {
        registerTool("UC04-T4", Tool.ToolStatus.IN_CABINET);

        mockMvc.perform(put("/tools/{id}/status", "UC04-T4")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStatus\":\"MISSING\",\"reason\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}