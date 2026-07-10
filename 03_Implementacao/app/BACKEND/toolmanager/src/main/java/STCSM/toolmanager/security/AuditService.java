package STCSM.toolmanager.security;

import STCSM.toolmanager.infrastructure.HashUtil;
import STCSM.toolmanager.model.SecurityAuditLog;
import STCSM.toolmanager.repository.SecurityAuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;


/**
 * Service responsible for recording security-related audit logs.
 * Each entry is chained to the previous one with a SHA-256 hash, making the
 * audit trail tamper-evident: deleting or altering any row breaks the chain.
 */
@Service
public class AuditService {

    private static final String GENESIS_HASH = "0".repeat(64);

    private final SecurityAuditLogRepository repository;
    private final Object chainLock = new Object();
    private String lastHash;


    /**
     * Constructs the AuditService.
     *
     * @param repository the repository for persisting security audit logs
     */
    public AuditService(SecurityAuditLogRepository repository) {
        this.repository = repository;
    }

    private String canonical(SecurityAuditLog entry) {
        return String.join("|", nz(entry.getPreviousHash()), String.valueOf(entry.getTimestamp()), nz(entry.getActor()), nz(entry.getAction()), nz(entry.getResource()), nz(entry.getStatus()), nz(entry.getDetails()), nz(entry.getIpAddress()));
    }

    private String nz(String value) {
        return value == null ? "" : value;
    }


    /**
     * Logs a security action into the audit trail.
     *
     * @param actor    the entity performing the action
     * @param action   the action performed
     * @param resource the resource affected
     * @param status   the outcome status of the action
     * @param details  additional details about the action
     * @param request  the HTTP request context for extracting IP address
     */
    public void log(String actor, String action, String resource, String status, String details, HttpServletRequest request) {
        synchronized (chainLock) {
            if (lastHash == null) {
                lastHash = repository.findTopByOrderByIdDesc().map(SecurityAuditLog::getEntryHash).orElse(GENESIS_HASH);
            }

            /**
             * Truncate to microseconds so the value we hash equals the value the
             * database stores. PostgreSQL `timestamp` keeps only microsecond
             * precision (and rounds); an in-memory LocalDateTime.now() can carry
             * sub-microsecond nanoseconds, which would make the recomputed hash
             * differ after a round-trip and raise a FALSE "tampered entry" alert.
             */
            SecurityAuditLog entry = SecurityAuditLog.builder().timestamp(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS)).actor(actor).action(action).resource(resource).status(status).details(details).ipAddress(request != null ? request.getRemoteAddr() : "system").previousHash(lastHash).build();

            entry.setEntryHash(HashUtil.sha256Hex(canonical(entry)));
            repository.save(entry);
            lastHash = entry.getEntryHash();
        }
    }


    /**
     * Walks the entire audit trail in insertion order and recomputes each entry's
     * hash to verify the chain has not been tampered with.
     *
     * @return the result of the verification
     */
    public AuditChainResult verifyChain() {
        List<SecurityAuditLog> entries = repository.findAllByOrderByIdAsc();
        String expectedPrevious = GENESIS_HASH;
        boolean chainStarted = false;
        for (SecurityAuditLog entry : entries) {
            boolean legacy = entry.getEntryHash() == null || entry.getEntryHash().isBlank();
            if (legacy) {
                if (chainStarted) {
                    return new AuditChainResult(false, entries.size(), entry.getId(), "Tampered entry: hash removed from a chained entry.");
                }
                continue;
            }
            if (!chainStarted) {
                expectedPrevious = entry.getPreviousHash();
                chainStarted = true;
            }
            if (!expectedPrevious.equals(entry.getPreviousHash())) {
                return new AuditChainResult(false, entries.size(), entry.getId(), "Broken link: previousHash does not match the prior entry's hash.");
            }
            String recomputed = HashUtil.sha256Hex(canonical(entry));
            if (!recomputed.equals(entry.getEntryHash())) {
                return new AuditChainResult(false, entries.size(), entry.getId(), "Tampered entry: stored hash does not match recomputed hash.");
            }
            expectedPrevious = entry.getEntryHash();
        }
        return new AuditChainResult(true, entries.size(), null, "Audit chain intact.");
    }

    public record AuditChainResult(boolean valid, long entryCount, Long brokenAtId, String message) {
    }
}