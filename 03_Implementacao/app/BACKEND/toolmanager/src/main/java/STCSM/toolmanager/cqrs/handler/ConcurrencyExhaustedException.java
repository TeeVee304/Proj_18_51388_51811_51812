package STCSM.toolmanager.cqrs.handler;

import java.util.List;

/**
 * Exception thrown when optimistic concurrency retries are exhausted for one or more aggregates.
 */
public class ConcurrencyExhaustedException extends RuntimeException {

    private final List<String> unresolvedToolIds;

    /**
     * Constructs a new ConcurrencyExhaustedException.
     *
     * @param unresolvedToolIds the list of tool identifiers that failed to resolve
     */
    public ConcurrencyExhaustedException(List<String> unresolvedToolIds) {
        super("Concurrency conflict unresolved after retries for tools: " + unresolvedToolIds);
        this.unresolvedToolIds = List.copyOf(unresolvedToolIds);
    }

    /**
     * Retrieves the list of tool identifiers that failed to resolve due to concurrency conflicts.
     *
     * @return the list of unresolved tool identifiers
     */
    public List<String> getUnresolvedToolIds() {
        return unresolvedToolIds;
    }
}
