package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanID;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.LoanRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * UC01 - Validar Autorizacao de Saida (Cancela).
 *
 * <p>Teste caixa-preta contra o endpoint real {@code GET /employees/{id}/exit-clearance}
 * (a parte do lado do backend deste UC — a outra metade, a resposta da cancela em si,
 * ja esta coberta pelo T6 manual no Gate Simulator). Sobe o contexto Spring completo
 * (@SpringBootTest), autentica-se via /auth/login como o utilizador real, e usa
 * MockMvc para simular pedidos HTTP reais — sem mocks no caminho de autenticacao ou
 * na logica de negocio.
 *
 * <p>NOTA: o login acontece uma unica vez em @BeforeAll (em vez de @BeforeEach) porque
 * /auth/login tem rate-limiting real por IP (5 tentativas/min, ver AuthController) —
 * chama-lo antes de cada teste, em varias classes deste pacote, esgotava esse limite
 * e devolvia 429 em vez de autenticar.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UC01_ExitClearanceTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private ToolRepository toolRepository;
    @Autowired
    private LoanRepository loanRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeAll
    void login() throws Exception {
        /**
         * The bootstrap admin account is created by DataInitializer on startup
         * with the documented default password — see DataInitializer.java.
         */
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
    }

    private Employee createTechnician(String id, String username) {
        Employee e = new Employee();
        e.setId(id);
        e.setFirstName("Tecnico");
        e.setLastName(id);
        e.setUsername(username);
        e.setPassword(passwordEncoder.encode("Xy9!Zq2wLp"));
        e.setRole(Employee.Role.TECHNICIAN);
        e.setSuspended(false);
        e.setMustChangePassword(false);
        return employeeRepository.save(e);
    }

    private Tool createTool(String id) {
        Tool t = new Tool();
        t.setId(id);
        t.setDescription("Chave de Fendas " + id);
        t.setStatus(Tool.ToolStatus.IN_USE);
        t.setLastUpdated(LocalDateTime.now());
        return toolRepository.save(t);
    }

    @Test
    void canExit_whenNoOpenLoans() throws Exception {
        Employee tech = createTechnician("UC01-E1", "uc01.tecnico1@tap.pt");

        mockMvc.perform(get("/employees/{id}/exit-clearance", tech.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canExit").value(true))
                .andExpect(jsonPath("$.pendingReturns").isEmpty());
    }

    @Test
    void cannotExit_whenToolNotReturned() throws Exception {
        Employee tech = createTechnician("UC01-E2", "uc01.tecnico2@tap.pt");
        Tool tool = createTool("UC01-T1");

        Loan loan = new Loan();
        LoanID loanId = new LoanID();
        loanId.setToolId(tool.getId());
        loanId.setEmployeeId(tech.getId());
        loanId.setWithdrawalDate(LocalDateTime.now());
        loan.setId(loanId);
        loan.setTool(tool);
        loan.setEmployee(tech);
        loan.setReturnDate(null);
        loanRepository.save(loan);

        mockMvc.perform(get("/employees/{id}/exit-clearance", tech.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canExit").value(false))
                .andExpect(jsonPath("$.pendingReturns[0].toolId").value(tool.getId()));
    }
}