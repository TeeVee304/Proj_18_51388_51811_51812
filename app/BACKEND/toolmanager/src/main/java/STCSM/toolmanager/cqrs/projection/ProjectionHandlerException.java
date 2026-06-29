package STCSM.toolmanager.cqrs.projection;

/**
 * Raised when an {@link EventHandler} fails to apply an event. Carries the
 * offending event so the runtime can roll back the apply transaction and then
 * record the failure (retry / dead-letter) in a separate transaction.
 */
public class ProjectionHandlerException extends RuntimeException {

    private final transient EventLog.LoggedEvent event;

    public ProjectionHandlerException(EventLog.LoggedEvent event, Throwable cause) {
        super("Failed to apply event id=" + event.id() + " type=" + event.eventType(), cause);
        this.event = event;
    }

    public EventLog.LoggedEvent getEvent() {
        return event;
    }
}
