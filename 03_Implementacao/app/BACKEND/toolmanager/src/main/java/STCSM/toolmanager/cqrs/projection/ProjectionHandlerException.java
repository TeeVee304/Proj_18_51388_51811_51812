package STCSM.toolmanager.cqrs.projection;

/**
 * Exception thrown when an error occurs while handling a projection event.
 */
public class ProjectionHandlerException extends RuntimeException {

    private final transient EventLog.LoggedEvent event;

    /**
     * Constructs a new ProjectionHandlerException.
     *
     * @param event the event that failed to process
     * @param cause the underlying cause of the failure
     */
    public ProjectionHandlerException(EventLog.LoggedEvent event, Throwable cause) {
        super("Failed to apply event id=" + event.id() + " type=" + event.eventType(), cause);
        this.event = event;
    }

    /**
     * Retrieves the event that failed processing.
     *
     * @return the logged event
     */
    public EventLog.LoggedEvent getEvent() {
        return event;
    }
}
