package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.ToolRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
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
 * UC07 - Consultar Alocacao de Ferramenta.
 *
 * <p>Teste caixa-preta contra o endpoint real {@code GET /tools/{id}/allocation}, autenticado
 * via /auth/login verdadeiro, exercitando o AllocationService/AllocationRepository reais
 * (findActiveAllocationByToolId), sem mocks.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UC07_QueryAllocationTest {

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
        c.setLocation("Hangar 6");
        c.setMacAddress("AA:BB:CC:DD:EE:" + id.substring(Math.max(0, id.length() - 2)));
        c.setCapacity(10);
        c.setNetworkStatus(Cabinet.NetworkStatus.ONLINE);
        c.setSuspended(false);
        return cabinetRepository.save(c);
    }

    private Tool createTool(String id) {
        Tool t = new Tool();
        t.setId(id);
        t.setDescription("Ferramenta " + id);
        t.setStatus(Tool.ToolStatus.IN_CABINET);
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
    void allocatedTool_returnsItsCabinet() throws Exception {
        Cabinet cabinet = createCabinet("UC07-C1");
        Tool tool = createTool("UC07-T1");
        allocate(tool, cabinet);

        mockMvc.perform(get("/tools/{id}/allocation", tool.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toolId").value("UC07-T1"))
                .andExpect(jsonPath("$.cabinetId").value("UC07-C1"))
                .andExpect(jsonPath("$.entryDate").exists());
    }

    @Test
    void unallocatedTool_returnsNotFound() throws Exception {
        createTool("UC07-T2");

        mockMvc.perform(get("/tools/{id}/allocation", "UC07-T2")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void deallocatedTool_noLongerReturnsAllocation() throws Exception {
        Cabinet cabinet = createCabinet("UC07-C2");
        Tool tool = createTool("UC07-T3");
        allocate(tool, cabinet);

        /**
         * Confirm it starts allocated...
         */
        mockMvc.perform(get("/tools/{id}/allocation", tool.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        /**
         * ...then deallocate it via the real endpoint and confirm the query reflects that.
         */
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/allocations/{toolId}/{cabinetId}", tool.getId(), cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tools/{id}/allocation", tool.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }
}