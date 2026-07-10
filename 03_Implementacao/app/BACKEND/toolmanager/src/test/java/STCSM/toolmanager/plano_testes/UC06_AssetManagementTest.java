package STCSM.toolmanager.plano_testes;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * UC06 - Gerir Ativos (Armarios, Ferramentas).
 *
 * <p>Teste caixa-preta contra os endpoints reais de CRUD do CabinetController e
 * ToolController, cobrindo tanto o caminho feliz (ADMIN consegue registar/remover)
 * como a restricao de papel (TECHNICIAN e rejeitado com 403 real do Spring Security
 * @PreAuthorize, nao um mock).
 *
 * <p>NOTA: o admin autentica-se via /auth/login real (uma unica vez, @BeforeAll —
 * ver justificacao de rate-limit em UC01_ExitClearanceTest). O token do tecnico e
 * gerado diretamente via JwtService (em vez de outro pedido a /auth/login) para nao
 * consumir mais uma tentativa do limite de 5/min; o filtro JWT/@PreAuthorize que a
 * asserçao de 403 depende continua 100% real, so a obtencao do token e mais direta.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UC06_AssetManagementTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private ToolRepository toolRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;

    private String adminToken;
    private String technicianToken;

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
        tech.setId("UC06-TECH1");
        tech.setFirstName("Tecnico");
        tech.setLastName("UC06");
        tech.setUsername("uc06.tecnico@tap.pt");
        tech.setPassword(passwordEncoder.encode("Xy9!Zq2wLp"));
        tech.setRole(Employee.Role.TECHNICIAN);
        tech.setSuspended(false);
        tech.setMustChangePassword(false);
        employeeRepository.save(tech);
        technicianToken = jwtService.generateToken(tech.getUsername());
    }

    @Test
    void admin_canCreateCabinet_andItPersists() throws Exception {
        String body = "{\"id\":\"UC06-C1\",\"location\":\"Hangar 5\"," +
                "\"macAddress\":\"AA:BB:CC:DD:EE:01\",\"capacity\":20,\"ipAddress\":\"10.0.0.10\"}";

        mockMvc.perform(post("/cabinets")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("UC06-C1"));
    }

    @Test
    void technician_cannotCreateCabinet_forbidden() throws Exception {
        String body = "{\"id\":\"UC06-C2\",\"location\":\"Hangar 5\"," +
                "\"macAddress\":\"AA:BB:CC:DD:EE:02\",\"capacity\":20,\"ipAddress\":\"10.0.0.11\"}";

        mockMvc.perform(post("/cabinets")
                        .header("Authorization", "Bearer " + technicianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canCreateTool_startsInCabinetStatus() throws Exception {
        String body = "{\"id\":\"UC06-T1\",\"description\":\"Torquimetro\"}";

        mockMvc.perform(post("/tools")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentStatus").value("IN_CABINET"));
    }

    @Test
    void admin_canDeleteTool_softDeletesIt() throws Exception {
        Tool t = new Tool();
        t.setId("UC06-T2");
        t.setDescription("Alicate");
        t.setStatus(Tool.ToolStatus.IN_CABINET);
        t.setLastUpdated(LocalDateTime.now());
        toolRepository.save(t);

        mockMvc.perform(delete("/tools/{id}", "UC06-T2")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/tools/{id}", "UC06-T2")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }
}
