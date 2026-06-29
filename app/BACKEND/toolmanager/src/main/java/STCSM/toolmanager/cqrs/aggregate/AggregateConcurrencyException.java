package STCSM.toolmanager.cqrs.aggregate;

/**
 * Raised when appending an event collides with another writer on the same
 * aggregate version (the {@code uk_domain_event_aggregate_version} unique
 * constraint, surfaced as Postgres SQLSTATE 23505).
 * <p>
 * This is a <b>transient</b>, recoverable signal: the caller is expected to
 * re-rehydrate the aggregate, re-decide on the fresh state, and re-append. It
 * deliberately makes optimistic-concurrency conflicts a first-class, catchable
 * type rather than a generic data-access error.
 */
public class AggregateConcurrencyException extends RuntimeException {

    private final String aggregateId;
    private final long attemptedVersion;

    public AggregateConcurrencyException(String aggregateId, long attemptedVersion, Throwable cause) {
        super("Version conflict on aggregate " + aggregateId + " at version " + attemptedVersion, cause);
        this.aggregateId = aggregateId;
        this.attemptedVersion = attemptedVersion;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public long getAttemptedVersion() {
        return attemptedVersion;
    }
}
