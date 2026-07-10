package STCSM.toolmanager.cqrs.aggregate;

import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.cqrs.event.EventTypeRegistry;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.model.DomainEvent;
import STCSM.toolmanager.repository.EventStoreRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository responsible for managing the persistence and retrieval of Tool aggregates
 * using event sourcing principles.
 */
@Repository
public class EventSourcedToolRepository {

    private static final Logger log = LoggerFactory.getLogger(EventSourcedToolRepository.class);

    private final EventStoreRepository eventStore;
    private final EventTypeRegistry eventTypeRegistry;
    private final ObjectMapper objectMapper;

    /**
     * Constructs a new EventSourcedToolRepository.
     *
     * @param eventStore        the event store repository for persistence
     * @param eventTypeRegistry the registry for resolving event types
     * @param objectMapper      the object mapper for serialization
     */
    public EventSourcedToolRepository(EventStoreRepository eventStore,
                                      EventTypeRegistry eventTypeRegistry,
                                      ObjectMapper objectMapper) {
        this.eventStore = eventStore;
        this.eventTypeRegistry = eventTypeRegistry;
        this.objectMapper = objectMapper;
    }

    /**
     * Loads a ToolAggregate from the event store by reconstructing its state from past events.
     *
     * @param toolId the identifier of the tool aggregate
     * @return the fully reconstructed ToolAggregate
     */
    public ToolAggregate load(String toolId) {
        List<DomainEvent> stream = eventStore.findByAggregateIdOrderByAggregateVersionAsc(toolId);
        List<ToolAggregate.VersionedEvent> events = new ArrayList<>(stream.size());
        for (DomainEvent de : stream) {
            DomainEventPayload payload = deserialize(de);
            if (payload == null) {
                continue; 
            }
            final long v = de.getAggregateVersion();
            events.add(new ToolAggregate.VersionedEvent() {
                @Override
                public DomainEventPayload payload() {
                    return payload;
                }

                @Override
                public long version() {
                    return v;
                }
            });
        }
        return ToolAggregate.rehydrate(toolId, events);
    }

    /**
     * Appends a sequence of domain events to the aggregate's event stream.
     *
     * @param toolId          the identifier of the tool aggregate
     * @param expectedVersion the expected current version of the aggregate
     * @param events          the list of events to append
     */
    public void save(String toolId, long expectedVersion, List<DomainEventPayload> events) {
        long version = expectedVersion;
        for (DomainEventPayload event : events) {
            version++;
            append(toolId, version, event);
        }
        
        
    }

    /**
     * Appends the initial registration event for a new tool aggregate.
     *
     * @param event the tool registered event
     */
    public void appendGenesis(ToolRegisteredEvent event) {
        append(event.toolId(), 1L, event);
    }

    /**
     * Checks whether an aggregate with the given identifier exists in the event store.
     *
     * @param toolId the identifier of the tool aggregate
     * @return true if the aggregate exists, false otherwise
     */
    public boolean exists(String toolId) {
        return eventStore.findMaxVersionByAggregateId(toolId).isPresent();
    }

    /**
     * Internal method to append a single domain event to the event store.
     *
     * @param aggregateId the identifier of the aggregate
     * @param version     the version of the aggregate for this event
     * @param event       the domain event payload
     */
    private void append(String aggregateId, long version, DomainEventPayload event) {
        try {
            String payloadJson = objectMapper.writeValueAsString(event);
            DomainEvent domainEvent = new DomainEvent(
                    aggregateId,
                    version,
                    event.getClass().getSimpleName(),
                    payloadJson,
                    event.occurredAt()
            );
            eventStore.save(domainEvent);
            log.info("Appended {} v{} for aggregate {}", domainEvent.getEventType(), version, aggregateId);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize event for aggregate " + aggregateId, e);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            
            
            
            
            if (isVersionConflict(e)) {
                throw new AggregateConcurrencyException(aggregateId, version, e);
            }
            throw e;
        }
    }

    /**
     * Determines whether a given database exception is caused by an optimistic concurrency conflict.
     *
     * @param e the data integrity violation exception
     * @return true if caused by a version conflict, false otherwise
     */
    private static boolean isVersionConflict(org.springframework.dao.DataIntegrityViolationException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof java.sql.SQLException sql && "23505".equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Deserializes a persistent domain event into its corresponding payload object.
     *
     * @param de the persistent domain event
     * @return the deserialized domain event payload, or null if type is unknown
     */
    private DomainEventPayload deserialize(DomainEvent de) {
        Class<? extends DomainEventPayload> type = eventTypeRegistry.resolveOrNull(de.getEventType());
        if (type == null) {
            return null;
        }
        try {
            return objectMapper.readValue(de.getPayload(), type);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to deserialize event " + de.getEventType() + " (id=" + de.getId() + ")", e);
        }
    }
}
