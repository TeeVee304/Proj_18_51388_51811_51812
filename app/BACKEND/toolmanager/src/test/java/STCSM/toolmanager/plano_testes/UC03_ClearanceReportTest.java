package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.ToolRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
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
 * UC03 - Emitir Clearance Report.
 *
 * <p>Teste caixa-preta contra os endpoints reais {@code GET /cabinets/{id}/clearance-report}
 * e {@code GET /cabinets/clearance-report} (relatorio agregado da instalacao), exercitando
 * o CabinetService/ClearanceReportRepository reais via MockMvc, sem mocks.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UC03_ClearanceReportTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CabinetRepository cabinetRepository;
    @Autowired
    private ToolRepository toolRepository;
    @Autowired
    private AllocationRepository allocationRepository;

    private String adminToken;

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
    }

    private Cabinet createCabinet(String id) {
        Cabinet c = new Cabinet();
        c.setId(id);
        c.setLocation("Hangar 3");
        c.setMacAddress("AA:BB:CC:DD:EE:" + id.substring(Math.max(0, id.length() - 2)));
        c.setCapacity(10);
        c.setNetworkStatus(Cabinet.NetworkStatus.ONLINE);
        c.setSuspended(false);
        return cabinetRepository.save(c);
    }

    private Tool createTool(String id, Tool.ToolStatus status) {
        Tool t = new Tool();
        t.setId(id);
        t.setDescription("Ferramenta " + id);
        t.setStatus(status);
        t.setLastUpdated(LocalDateTime.now());
        return toolRepository.save(t);
    }

    private void allocate(Tool tool, Cabinet cabinet) {
        AllocationID id = new AllocationID();
        id.setToolId(tool.getId());
        id.setCabinetId(cabinet.getId());
        id.setEntryDate(LocalDateTime.now());
        Allocation a = new Allocation();
        a.setId(id);
        a.setTool(tool);
        a.setCabinet(cabinet);
        allocationRepository.save(a);
    }

    @Test
    void cabinetCleared_whenAllToolsInCabinet() throws Exception {
        Cabinet cabinet = createCabinet("UC03-C1");
        Tool t1 = createTool("UC03-T1", Tool.ToolStatus.IN_CABINET);
        Tool t2 = createTool("UC03-T2", Tool.ToolStatus.IN_CABINET);
        allocate(t1, cabinet);
        allocate(t2, cabinet);

        mockMvc.perform(get("/cabinets/{id}/clearance-report", cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cleared").value(true))
                .andExpect(jsonPath("$.totalAllocated").value(2))
                .andExpect(jsonPath("$.missingTools").isEmpty());
    }

    @Test
    void cabinetNotCleared_whenToolInUse() throws Exception {
        Cabinet cabinet = createCabinet("UC03-C2");
        Tool t1 = createTool("UC03-T3", Tool.ToolStatus.IN_CABINET);
        Tool t2 = createTool("UC03-T4", Tool.ToolStatus.IN_USE);
        allocate(t1, cabinet);
        allocate(t2, cabinet);

        mockMvc.perform(get("/cabinets/{id}/clearance-report", cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cleared").value(false))
                .andExpect(jsonPath("$.missingTools[0].toolId").value(t2.getId()));
    }

    @Test
    void facilityReport_aggregatesAcrossCabinets() throws Exception {
        Cabinet clearCabinet = createCabinet("UC03-C3");
        Tool clearTool = createTool("UC03-T5", Tool.ToolStatus.IN_CABINET);
        allocate(clearTool, clearCabinet);

        Cabinet dirtyCabinet = createCabinet("UC03-C4");
        Tool missingTool = createTool("UC03-T6", Tool.ToolStatus.MISSING);
        allocate(missingTool, dirtyCabinet);

        mockMvc.perform(get("/cabinets/clearance-report")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cleared").value(false))
                .andExpect(jsonPath("$.totalMissing").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }
}
