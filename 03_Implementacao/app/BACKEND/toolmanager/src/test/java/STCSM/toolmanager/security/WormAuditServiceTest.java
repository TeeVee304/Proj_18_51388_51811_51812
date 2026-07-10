package STCSM.toolmanager.security;

import STCSM.toolmanager.model.SecurityAuditLog;
import STCSM.toolmanager.repository.IntegritySnapshotRepository;
import STCSM.toolmanager.repository.SecurityAuditLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verifies the append-only WORM anchoring: signatures, the anchor hash-chain, and
 * cross-checking of the latest anchor against the (mocked) database.
 */
class WormAuditServiceTest {

    private SecurityAuditLogRepository auditRepo;
    private IntegritySnapshotRepository snapRepo;
    private SnapshotSigningService signing;
    private Path wormFile;

    @BeforeEach
    void setUp(@TempDir Path dir) throws Exception {
        auditRepo = mock(SecurityAuditLogRepository.class);
        snapRepo = mock(IntegritySnapshotRepository.class);
        /**
         * Real signing service with an ephemeral in-memory keypair.
         */
        signing = new SnapshotSigningService("", "", dir.resolve("keys.properties").toString());
        signing.init();
        wormFile = dir.resolve("worm.jsonl");
        when(snapRepo.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
    }

    private WormAuditService newService() {
        return new WormAuditService(auditRepo, snapRepo, signing, new ObjectMapper(), wormFile.toString(), true);
    }

    private SecurityAuditLog auditHead(long id, String hash) {
        return SecurityAuditLog.builder().id(id).entryHash(hash).previousHash("prev").build();
    }

    @Test
    void appendsAndVerifiesAChainOfAnchors() {
        when(auditRepo.findTopByOrderByIdDesc()).thenReturn(Optional.of(auditHead(5L, "hashfive")));
        when(auditRepo.findById(5L)).thenReturn(Optional.of(auditHead(5L, "hashfive")));
        WormAuditService svc = newService();

        svc.appendAnchor();
        svc.appendAnchor();

        WormAuditService.WormVerificationResult r = svc.verify();
        assertTrue(r.valid(), r.message());
        assertEquals(2, r.anchorCount());
    }

    @Test
    void detectsAnEditedAnchorLine() throws Exception {
        when(auditRepo.findTopByOrderByIdDesc()).thenReturn(Optional.of(auditHead(5L, "hashfive")));
        when(auditRepo.findById(5L)).thenReturn(Optional.of(auditHead(5L, "hashfive")));
        WormAuditService svc = newService();
        svc.appendAnchor();

        /**
         * Tamper: flip the anchored audit hash directly in the file.
         */
        String tampered = Files.readString(wormFile).replace("hashfive", "hax0red");
        Files.writeString(wormFile, tampered);

        WormAuditService.WormVerificationResult r = svc.verify();
        assertFalse(r.valid());
    }

    @Test
    void detectsRemovalOfAnchorLine() {
        when(auditRepo.findTopByOrderByIdDesc()).thenReturn(Optional.of(auditHead(5L, "hashfive")));
        when(auditRepo.findById(5L)).thenReturn(Optional.of(auditHead(5L, "hashfive")));
        WormAuditService svc = newService();
        svc.appendAnchor(); /** seq 1 */
        svc.appendAnchor(); /** seq 2 -> chains onto seq 1 */
        WormAuditService.WormVerificationResult before = svc.verify();
        assertTrue(before.valid(), before.message());

        /**
         * Recreate with only the second anchor -> its prevAnchorHash no longer matches genesis.
         */
        List<String> anchors;
        try {
            anchors = Files.readAllLines(wormFile);
            Files.writeString(wormFile, anchors.get(1) + System.lineSeparator());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        WormAuditService.WormVerificationResult r = svc.verify();
        assertFalse(r.valid());
    }

    @Test
    void detectsDatabaseRewriteBelowAnchor() {
        when(auditRepo.findTopByOrderByIdDesc()).thenReturn(Optional.of(auditHead(5L, "hashfive")));
        WormAuditService svc = newService();
        svc.appendAnchor();

        /**
         * Simulate the DB being rewritten: entry #5 now carries a different hash.
         */
        when(auditRepo.findById(5L)).thenReturn(Optional.of(auditHead(5L, "rewritten")));

        WormAuditService.WormVerificationResult r = svc.verify();
        assertFalse(r.valid());
        assertTrue(r.message().toLowerCase().contains("tamper"));
    }

    @Test
    void detectsDatabaseRollback() {
        when(auditRepo.findTopByOrderByIdDesc()).thenReturn(Optional.of(auditHead(5L, "hashfive")));
        WormAuditService svc = newService();
        svc.appendAnchor();

        /**
         * Simulate rollback: the anchored entry no longer exists in the DB.
         */
        when(auditRepo.findById(5L)).thenReturn(Optional.empty());

        WormAuditService.WormVerificationResult r = svc.verify();
        assertFalse(r.valid());
    }
}