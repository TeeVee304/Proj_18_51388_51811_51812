package STCSM.toolmanager.security;

import STCSM.toolmanager.infrastructure.HashUtil;
import STCSM.toolmanager.model.IntegritySnapshot;
import STCSM.toolmanager.model.SecurityAuditLog;
import STCSM.toolmanager.repository.IntegritySnapshotRepository;
import STCSM.toolmanager.repository.SecurityAuditLogRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Write-Once / append-only (WORM) external anchoring of the tamper-evidence state.
 *
 * <p>The database already carries a hash-chained audit log and RSA-signed integrity
 * snapshots. Those defend against an attacker with <em>read</em> access, but an
 * attacker with full <em>write</em> access to the database could rewrite history
 * and regenerate a fresh baseline snapshot. To close that gap we periodically
 * append a signed <strong>anchor</strong> to an append-only file that lives outside
 * the database (ideally on WORM/immutable storage). Each anchor:
 * <ul>
 *   <li>records the current head of the audit chain and of the integrity snapshot,</li>
 *   <li>is signed with the RSA private key ({@link SnapshotSigningService}), so it
 *       cannot be forged without the offline key, and</li>
 *   <li>chains to the previous anchor's hash, so truncating or editing the file is
 *       itself detectable.</li>
 * </ul>
 *
 * <p>Verification cross-checks the latest anchor against the live database: if the
 * database was rolled back below, or rewritten at/under, an anchored point, the
 * stored audit hash no longer matches and tampering is revealed.
 *
 * <p>Industry alignment: ISO/IEC 27001 A.12.4 (event logging &amp; protection of log
 * information), NIST SP 800-92 (log management / integrity), SOC 2 CC7.
 */
@Service
public class WormAuditService {

    private static final Logger log = LoggerFactory.getLogger(WormAuditService.class);
    private static final String GENESIS = "0".repeat(64);

    private final SecurityAuditLogRepository auditLogRepository;
    private final IntegritySnapshotRepository snapshotRepository;
    private final SnapshotSigningService signingService;
    private final ObjectMapper objectMapper;
    private final Path wormFile;
    private final boolean enabled;
    private final Object writeLock = new Object();

    public WormAuditService(SecurityAuditLogRepository auditLogRepository,
                            IntegritySnapshotRepository snapshotRepository,
                            SnapshotSigningService signingService,
                            ObjectMapper objectMapper,
                            @Value("${stcsm.security.worm-file:worm-audit-log.jsonl}") String wormFilePath,
                            @Value("${stcsm.security.worm-enabled:true}") boolean enabled) {
        this.auditLogRepository = auditLogRepository;
        this.snapshotRepository = snapshotRepository;
        this.signingService = signingService;
        this.objectMapper = objectMapper;
        this.wormFile = Path.of(wormFilePath);
        this.enabled = enabled;
    }

    /**
     * Appends a fresh signed, chained anchor capturing the current audit-chain and
     * integrity-snapshot heads. No-op (returns null) when WORM anchoring is disabled.
     *
     * @return the anchor that was written, or null if disabled / on failure
     */
    public WormAnchor appendAnchor() {
        if (!enabled) {
            return null;
        }
        synchronized (writeLock) {
            try {
                List<WormAnchor> existing = readAnchors();
                long seq = existing.isEmpty() ? 1 : existing.get(existing.size() - 1).seq() + 1;
                String prevHash = existing.isEmpty() ? GENESIS : existing.get(existing.size() - 1).anchorHash();

                SecurityAuditLog auditHead = auditLogRepository.findTopByOrderByIdDesc().orElse(null);
                IntegritySnapshot snapHead = snapshotRepository.findTopByOrderByIdDesc().orElse(null);

                Map<String, Object> a = new LinkedHashMap<>();
                a.put("seq", seq);
                a.put("createdAt", LocalDateTime.now().truncatedTo(ChronoUnit.MICROS).toString());
                a.put("auditLastId", auditHead != null ? auditHead.getId() : 0L);
                a.put("auditHeadHash", auditHead != null ? nz(auditHead.getEntryHash()) : "");
                a.put("snapshotId", snapHead != null ? snapHead.getId() : 0L);
                a.put("snapshotEventCount", snapHead != null ? snapHead.getEventCount() : 0L);
                a.put("snapshotLastEventId", snapHead != null ? snapHead.getLastEventId() : 0L);
                a.put("snapshotChainHash", snapHead != null ? nz(snapHead.getSha256Hash()) : "");
                a.put("prevAnchorHash", prevHash);

                String canonical = canonical(a);
                a.put("signature", signingService.sign(canonical));

                String line = objectMapper.writeValueAsString(a);
                if (wormFile.getParent() != null) {
                    Files.createDirectories(wormFile.getParent());
                }
                Files.writeString(wormFile, line + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);

                log.info("WORM anchor #{} appended (auditLastId={}, snapshotId={}).",
                        seq, a.get("auditLastId"), a.get("snapshotId"));
                return toAnchor(objectMapper.readTree(line));
            } catch (Exception e) {
                log.error("Failed to append WORM audit anchor.", e);
                return null;
            }
        }
    }

    /**
     * Verifies the WORM anchor log end to end: every anchor's RSA signature, the
     * append-only hash chain between anchors, and a cross-check of the latest anchor
     * against the live database (detecting rollback or rewrite of the audit log).
     *
     * @return the verification result
     */
    public WormVerificationResult verify() {
        if (!enabled) {
            return new WormVerificationResult(true, 0, null, "WORM anchoring disabled.");
        }
        List<WormAnchor> anchors;
        try {
            anchors = readAnchors();
        } catch (IOException e) {
            return new WormVerificationResult(false, 0, null, "Could not read WORM log: " + e.getMessage());
        }
        if (anchors.isEmpty()) {
            return new WormVerificationResult(true, 0, null, "No WORM anchors recorded yet.");
        }

        String expectedPrev = GENESIS;
        for (WormAnchor anchor : anchors) {
            if (!signingService.verify(anchor.canonical(), anchor.signature())) {
                return new WormVerificationResult(false, anchors.size(), anchor.seq(),
                        "Invalid signature on anchor #" + anchor.seq() + " (forged or altered).");
            }
            if (!expectedPrev.equals(anchor.prevAnchorHash())) {
                return new WormVerificationResult(false, anchors.size(), anchor.seq(),
                        "Broken WORM chain at anchor #" + anchor.seq() + " (a prior anchor was removed or edited).");
            }
            expectedPrev = anchor.anchorHash();
        }

        WormAnchor latest = anchors.get(anchors.size() - 1);
        if (latest.auditLastId() > 0) {
            Optional<SecurityAuditLog> anchored = auditLogRepository.findById(latest.auditLastId());
            if (anchored.isEmpty()) {
                return new WormVerificationResult(false, anchors.size(), latest.seq(),
                        "Database rollback detected: audit entry #" + latest.auditLastId()
                                + " anchored externally is missing from the database.");
            }
            if (!nz(anchored.get().getEntryHash()).equals(latest.auditHeadHash())) {
                return new WormVerificationResult(false, anchors.size(), latest.seq(),
                        "Tampering detected: audit entry #" + latest.auditLastId()
                                + " no longer matches the externally anchored hash.");
            }
        }
        return new WormVerificationResult(true, anchors.size(), null,
                "WORM log intact: " + anchors.size() + " anchors verified and consistent with the database.");
    }

    private List<WormAnchor> readAnchors() throws IOException {
        List<WormAnchor> anchors = new ArrayList<>();
        if (!Files.exists(wormFile)) {
            return anchors;
        }
        for (String line : Files.readAllLines(wormFile, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                anchors.add(toAnchor(objectMapper.readTree(line)));
            }
        }
        return anchors;
    }

    private WormAnchor toAnchor(JsonNode n) {
        return new WormAnchor(
                n.path("seq").asLong(),
                n.path("createdAt").asText(""),
                n.path("auditLastId").asLong(),
                n.path("auditHeadHash").asText(""),
                n.path("snapshotId").asLong(),
                n.path("snapshotEventCount").asLong(),
                n.path("snapshotLastEventId").asLong(),
                n.path("snapshotChainHash").asText(""),
                n.path("prevAnchorHash").asText(""),
                n.path("signature").asText(""));
    }

    private static String canonical(Map<String, Object> a) {
        return String.join("|",
                String.valueOf(a.get("seq")),
                String.valueOf(a.get("createdAt")),
                String.valueOf(a.get("auditLastId")),
                String.valueOf(a.get("auditHeadHash")),
                String.valueOf(a.get("snapshotId")),
                String.valueOf(a.get("snapshotEventCount")),
                String.valueOf(a.get("snapshotLastEventId")),
                String.valueOf(a.get("snapshotChainHash")),
                String.valueOf(a.get("prevAnchorHash")));
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }

    /**
     * One external anchor line. {@link #canonical()} rebuilds exactly the string that
     * was signed, and {@link #anchorHash()} is the value the next anchor chains onto.
     */
    public record WormAnchor(long seq, String createdAt, long auditLastId, String auditHeadHash,
                             long snapshotId, long snapshotEventCount, long snapshotLastEventId,
                             String snapshotChainHash, String prevAnchorHash, String signature) {
        public String canonical() {
            return String.join("|", String.valueOf(seq), createdAt, String.valueOf(auditLastId), auditHeadHash,
                    String.valueOf(snapshotId), String.valueOf(snapshotEventCount), String.valueOf(snapshotLastEventId),
                    snapshotChainHash, prevAnchorHash);
        }

        public String anchorHash() {
            return HashUtil.sha256Hex(canonical());
        }
    }

    public record WormVerificationResult(boolean valid, int anchorCount, Long brokenAtSeq, String message) {
    }
}
