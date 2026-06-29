package STCSM.toolmanager.cqrs.handler;

import java.util.List;

/**
 * Raised when one or more tools in a command could not be applied within the
 * configured number of optimistic-concurrency retries.
 * <p>
 * Surfaced to the caller as HTTP 409 so the cabinet's store-and-forward layer
 * re-queues and replays the command; already-applied tools become no-ops on
 * replay (the aggregate re-decides from fresh state).
 */
public class ConcurrencyExhaustedException extends RuntimeException {

    private final List<String> unresolvedToolIds;

    public ConcurrencyExhaustedException(List<String> unresolvedToolIds) {
        super("Concurrency conflict unresolved after retries for tools: " + unresolvedToolIds);
        this.unresolvedToolIds = List.copyOf(unresolvedToolIds);
    }

    public List<String> getUnresolvedToolIds() {
        return unresolvedToolIds;
    }
}
