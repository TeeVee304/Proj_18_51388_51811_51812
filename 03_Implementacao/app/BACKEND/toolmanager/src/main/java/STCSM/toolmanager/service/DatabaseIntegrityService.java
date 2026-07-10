package STCSM.toolmanager.service;

import STCSM.toolmanager.infrastructure.HashUtil;
import STCSM.toolmanager.model.DomainEvent;
import STCSM.toolmanager.model.IntegritySnapshot;
import STCSM.toolmanager.repository.EventStoreRepository;
import STCSM.toolmanager.repository.IntegritySnapshotRepository;
import STCSM.toolmanager.security.AuditService;
import STCSM.toolmanager.security.SnapshotSigningService;
import STCSM.toolmanager.security.WormAuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;


/**
 *Cadeia de Integridade (Event Store): Reconstrói, verifica e guarda em snapshot a hash-chain do histórico de eventos da base de dados.
 */


@Service
public class DatabaseIntegrityService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseIntegrityService.class);

    private final EventStoreRepository eventStoreRepository;
    private final IntegritySnapshotRepository snapshotRepository;
    private final AuditService auditService;
    private final SnapshotSigningService snapshotSigningService;
    private final WormAuditService wormAuditService;

    public DatabaseIntegrityService(EventStoreRepository eventStoreRepository, IntegritySnapshotRepository snapshotRepository, AuditService auditService, SnapshotSigningService snapshotSigningService, WormAuditService wormAuditService) {
        this.eventStoreRepository = eventStoreRepository;
        this.snapshotRepository = snapshotRepository;
        this.auditService = auditService;
        this.snapshotSigningService = snapshotSigningService;
        this.wormAuditService = wormAuditService;
    }

    private String computeChainHash(List<DomainEvent> events) {
        String runningHash = "";
        for (DomainEvent event : events) {
            String entry = runningHash + "|" + event.getId() + "|" + event.getAggregateId() + "|" + event.getAggregateVersion() + "|" + event.getEventType() + "|" + event.getPayload() + "|" + event.getTimestamp();
            runningHash = HashUtil.sha256Hex(entry);
        }
        return runningHash;
    }

    @Transactional
    public IntegritySnapshot snapshotCurrentState() {
        List<DomainEvent> events = eventStoreRepository.findAllByOrderByIdAsc();
        long lastEventId = events.isEmpty() ? 0L : events.get(events.size() - 1).getId();
        String hash = computeChainHash(events);
        /**
         * Truncate to microseconds: the RSA signature covers computedAt, and the
         * database stores only microsecond precision. Signing a sub-microsecond
         * value would make the signature fail to verify after a round-trip and
         * wrongly report the snapshot row as tampered with.
         */
        IntegritySnapshot snapshot = new IntegritySnapshot(events.size(), lastEventId, hash, LocalDateTime.now().truncatedTo(ChronoUnit.MICROS), null);
        String signature = snapshotSigningService.sign(snapshot.signedPayload());
        IntegritySnapshot signed = new IntegritySnapshot(snapshot.getEventCount(), snapshot.getLastEventId(), snapshot.getSha256Hash(), snapshot.getComputedAt(), signature);
        return snapshotRepository.save(signed);
    }

    @Transactional
    public IntegrityVerificationResult verifyAgainstLastSnapshot() {
        Optional<IntegritySnapshot> lastSnapshot = snapshotRepository.findTopByOrderByIdDesc();

        if (lastSnapshot.isEmpty()) {
            IntegritySnapshot baseline = snapshotCurrentState();
            log.info("No previous integrity snapshot found. Baseline recorded with {} events (hash {}).", baseline.getEventCount(), baseline.getSha256Hash());
            return new IntegrityVerificationResult(true, "No previous snapshot; baseline recorded.", baseline);
        }

        IntegritySnapshot previous = lastSnapshot.get();

        boolean legacyUnsigned = previous.getSignature() == null || previous.getSignature().isBlank();
        if (!legacyUnsigned) {
            boolean signatureValid = snapshotSigningService.verify(previous.signedPayload(), previous.getSignature());
            if (!signatureValid) {
                log.error("DATABASE INTEGRITY CHECK FAILED: the signature of the snapshot from {} is invalid. " + "The snapshot row itself was tampered with.", previous.getComputedAt());
                auditService.log("SYSTEM", "DB_INTEGRITY_CHECK", "INTEGRITY_SNAPSHOT", "SECURITY_FAILURE", "Invalid snapshot signature for snapshot from " + previous.getComputedAt(), null);
                IntegritySnapshot rebaselined = snapshotCurrentState();
                return new IntegrityVerificationResult(false, "Integrity check FAILED: snapshot signature invalid (tampered snapshot).", rebaselined);
            }
        } else {
            log.warn("Snapshot from {} is unsigned (legacy). Performing best-effort hash comparison and re-baselining with a signed snapshot.", previous.getComputedAt());
            auditService.log("SYSTEM", "DB_INTEGRITY_CHECK", "INTEGRITY_SNAPSHOT", "WARNING", "Unsigned legacy snapshot from " + previous.getComputedAt() + "; re-baselined with signature", null);
        }

        List<DomainEvent> eventsUpToPrevious = eventStoreRepository.findByIdLessThanEqualOrderByIdAsc(previous.getLastEventId());
        String recomputedHash = computeChainHash(eventsUpToPrevious);

        boolean matches = eventsUpToPrevious.size() == previous.getEventCount() && recomputedHash.equals(previous.getSha256Hash());

        if (!matches) {
            log.error("DATABASE INTEGRITY CHECK FAILED: recomputed hash for the first {} events does not match " + "the signed snapshot recorded on {}. Possible data tampering while the database was unavailable.", previous.getEventCount(), previous.getComputedAt());
            auditService.log("SYSTEM", "DB_INTEGRITY_CHECK", "EVENT_STORE", "SECURITY_FAILURE", "Recomputed hash mismatch against signed snapshot from " + previous.getComputedAt(), null);
        } else {
            log.info("Database integrity check passed against signed snapshot from {}.", previous.getComputedAt());
        }

        IntegritySnapshot newSnapshot = snapshotCurrentState();

        return new IntegrityVerificationResult(matches, matches ? "Integrity check passed." : "Integrity check FAILED: possible tampering detected.", newSnapshot);
    }

    @Transactional
    public FullIntegrityResult verifyAll() {
        IntegrityVerificationResult eventStore = verifyAgainstLastSnapshot();
        AuditService.AuditChainResult auditChain = auditService.verifyChain();

        if (!auditChain.valid()) {
            log.error("AUDIT LOG INTEGRITY CHECK FAILED at entry id {}: {}", auditChain.brokenAtId(), auditChain.message());
        } else {
            log.info("Audit log chain verified: {} entries intact.", auditChain.entryCount());
        }

        /**
         * Anchor the freshly verified state to the append-only WORM log so the
         * current audit/snapshot heads are preserved outside the database.
         */
        wormAuditService.appendAnchor();

        return new FullIntegrityResult(eventStore.valid() && auditChain.valid(), eventStore, auditChain);
    }

    public record IntegrityVerificationResult(boolean valid, String message, IntegritySnapshot latestSnapshot) {
    }

    public record FullIntegrityResult(boolean valid, IntegrityVerificationResult eventStore,
                                      AuditService.AuditChainResult auditChain) {
    }

    @Override
    public void run(ApplicationArguments args) {
        FullIntegrityResult result = verifyAll();
        if (result.valid()) {
            log.info("Startup integrity verification passed (event store + audit log).");
        } else {
            log.error("STARTUP INTEGRITY VERIFICATION FAILED — investigate possible tampering before trusting data.");
        }
    }
}