package STCSM.toolmanager.cqrs.aggregate;

/**
 * Exception thrown when a version conflict is detected during an aggregate save operation.
 */
public class AggregateConcurrencyException extends RuntimeException {

    private final String aggregateId;
    private final long attemptedVersion;

    /**
     * Constructs a new AggregateConcurrencyException.
     *
     * @param aggregateId      the unique identifier of the aggregate
     * @param attemptedVersion the version number that caused the conflict
     * @param cause            the underlying cause of the exception
     */
    public AggregateConcurrencyException(String aggregateId, long attemptedVersion, Throwable cause) {
        super("Version conflict on aggregate " + aggregateId + " at version " + attemptedVersion, cause);
        this.aggregateId = aggregateId;
        this.attemptedVersion = attemptedVersion;
    }

    /**
     * Retrieves the identifier of the aggregate involved in the conflict.
     *
     * @return the aggregate identifier
     */
    public String getAggregateId() {
        return aggregateId;
    }

    /**
     * Retrieves the version number that was attempted.
     *
     * @return the attempted version number
     */
    public long getAttemptedVersion() {
        return attemptedVersion;
    }
}
