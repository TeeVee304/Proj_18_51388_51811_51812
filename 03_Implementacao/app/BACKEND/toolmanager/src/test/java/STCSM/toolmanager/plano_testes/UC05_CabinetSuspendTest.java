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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * UC05 - Suspender Armario (Bypass).
 *
 * <p>Teste caixa-preta contra os endpoints reais {@code PUT /cabinets/{id}/suspend} e
 * {@code PUT /cabinets/{id}/resume}, exercitando o CabinetService e a coluna real
 * {@code suspended} do Cabinet (a mesma cuja migracao de esquema foi corrigida nesta
 * sessao - ver Cabinet.java, columnDefinition com DEFAULT false).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UC05_CabinetSuspendTest {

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
        c.setMacAddress("AA:BB:CC:DD:FF:" + id.substring(Math.max(0, id.length() - 2)));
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
    void suspend_noPendingTools_succeedsCleanly() throws Exception {
        Cabinet cabinet = createCabinet("UC05-C1");
        Tool t = createTool("UC05-T1", Tool.ToolStatus.IN_CABINET);
        allocate(t, cabinet);

        mockMvc.perform(put("/cabinets/{id}/suspend", cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspended").value(true))
                .andExpect(jsonPath("$.pendencies").value(false));

        Cabinet reloaded = cabinetRepository.findById(cabinet.getId()).orElseThrow();
        assertTrue(reloaded.isSuspended());
    }

    @Test
    void suspend_withInUseTool_flagsPendencies() throws Exception {
        Cabinet cabinet = createCabinet("UC05-C2");
        Tool t = createTool("UC05-T2", Tool.ToolStatus.IN_USE);
        allocate(t, cabinet);

        mockMvc.perform(put("/cabinets/{id}/suspend", cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspended").value(true))
                .andExpect(jsonPath("$.pendencies").value(true))
                .andExpect(jsonPath("$.pendingTools[0].toolId").value(t.getId()));
    }

    @Test
    void suspendingAlreadySuspendedCabinet_isRejectedAsConflict() throws Exception {
        Cabinet cabinet = createCabinet("UC05-C3");
        cabinet.setSuspended(true);
        cabinetRepository.save(cabinet);

        mockMvc.perform(put("/cabinets/{id}/suspend", cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());
    }

    @Test
    void resume_clearsSuspendedFlag() throws Exception {
        Cabinet cabinet = createCabinet("UC05-C4");
        cabinet.setSuspended(true);
        cabinetRepository.save(cabinet);

        mockMvc.perform(put("/cabinets/{id}/resume", cabinet.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspended").value(false));

        Cabinet reloaded = cabinetRepository.findById(cabinet.getId()).orElseThrow();
        assertFalse(reloaded.isSuspended());
    }
}
