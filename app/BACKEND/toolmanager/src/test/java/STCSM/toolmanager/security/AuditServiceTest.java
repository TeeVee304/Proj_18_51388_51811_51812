package STCSM.toolmanager.security;

import STCSM.toolmanager.model.SecurityAuditLog;
import STCSM.toolmanager.repository.SecurityAuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private SecurityAuditLogRepository repository;

    private AuditService auditService;
    private final List<SecurityAuditLog> store = new ArrayList<>();

    @BeforeEach
    void setUp() {
        store.clear();
        auditService = new AuditService(repository);

        when(repository.save(any(SecurityAuditLog.class))).thenAnswer(invocation -> {
            SecurityAuditLog entry = invocation.getArgument(0);
            entry.setId((long) (store.size() + 1));
            store.add(entry);
            return entry;
        });
        when(repository.findTopByOrderByIdDesc()).thenAnswer(invocation ->
                store.isEmpty() ? Optional.empty() : Optional.of(store.get(store.size() - 1)));
        when(repository.findAllByOrderByIdAsc()).thenAnswer(invocation -> new ArrayList<>(store));
    }

    @Test
    void intactChainVerifiesSuccessfully() {
        auditService.log("admin", "LOGIN", "AUTH", "SUCCESS", "ok", null);
        auditService.log("admin", "REMOTE_LOCK", "CABINET_1", "SUCCESS", "locked", null);
        auditService.log("admin", "EMIT_CLEARANCE_REPORT", "CABINET_1", "SUCCESS", "cleared", null);

        AuditService.AuditChainResult result = auditService.verifyChain();

        assertTrue(result.valid());
    }

    @Test
    void tamperedEntryBreaksTheChain() {
        auditService.log("admin", "LOGIN", "AUTH", "SUCCESS", "ok", null);
        auditService.log("admin", "REMOTE_LOCK", "CABINET_1", "SUCCESS", "locked", null);

        store.get(0).setDetails("tampered-after-the-fact");

        AuditService.AuditChainResult result = auditService.verifyChain();

        assertFalse(result.valid());
    }

    @Test
    void deletedEntryBreaksTheChain() {
        auditService.log("admin", "LOGIN", "AUTH", "SUCCESS", "ok", null);
        auditService.log("admin", "REMOTE_LOCK", "CABINET_1", "SUCCESS", "locked", null);
        auditService.log("admin", "REMOTE_UNLOCK", "CABINET_1", "SUCCESS", "unlocked", null);

        store.remove(1);

        AuditService.AuditChainResult result = auditService.verifyChain();

        assertFalse(result.valid());
    }
}
