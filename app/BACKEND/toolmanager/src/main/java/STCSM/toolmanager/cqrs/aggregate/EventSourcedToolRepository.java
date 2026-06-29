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
 * Loads and persists {@link ToolAggregate} instances against the operational
 * Event Store.
 * <p>
 * Loading rehydrates the aggregate from its event stream (the write model is
 * derived from events, not from the SQL read model). Saving appends new events
 * with monotonically increasing versions, relying on the
 * {@code (aggregateId, aggregateVersion)} unique constraint for optimistic
 * concurrency, and republishes them so the asynchronous projectors update the
 * read model live.
 */
@Repository
public class EventSourcedToolRepository {

    private static final Logger log = LoggerFactory.getLogger(EventSourcedToolRepository.class);

    private final EventStoreRepository eventStore;
    private final EventTypeRegistry eventTypeRegistry;
    private final ObjectMapper objectMapper;

    public EventSourcedToolRepository(EventStoreRepository eventStore,
                                      EventTypeRegistry eventTypeRegistry,
                                      ObjectMapper objectMapper) {
        this.eventStore = eventStore;
        this.eventTypeRegistry = eventTypeRegistry;
        this.objectMapper = objectMapper;
    }

    /**
     * Rehydrates the tool aggregate from its persisted event stream.
     *
     * @param toolId The tool (aggregate) id.
     * @return The reconstructed aggregate (not registered if no events exist).
     */
    public ToolAggregate load(String toolId) {
        List<DomainEvent> stream = eventStore.findByAggregateIdOrderByAggregateVersionAsc(toolId);
        List<ToolAggregate.VersionedEvent> events = new ArrayList<>(stream.size());
        for (DomainEvent de : stream) {
            DomainEventPayload payload = deserialize(de);
            if (payload == null) {
                continue; // event type not part of the tool aggregate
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
     * Appends the given events to the aggregate's stream and publishes them for
     * live projection.
     *
     * @param toolId          The aggregate id.
     * @param expectedVersion The version the caller observed when deciding
     *                        (the rehydrated aggregate version).
     * @param events          The new events to append (may be empty).
     */
    public void save(String toolId, long expectedVersion, List<DomainEventPayload> events) {
        long version = expectedVersion;
        for (DomainEventPayload event : events) {
            version++;
            append(toolId, version, event);
        }
        // No in-memory publish: the appended events are picked up from the
        // durable Event Store by the checkpointed InventoryProjectionDispatcher.
    }

    /**
     * Appends a genesis {@link ToolRegisteredEvent} (version 1) without
     * publishing it. Used when a tool is created: the read-model row is written
     * synchronously by the service, so the event only needs to exist in the
     * store to make a future rebuild possible.
     *
     * @param event The genesis event.
     */
    public void appendGenesis(ToolRegisteredEvent event) {
        append(event.toolId(), 1L, event);
    }

    /** @return true if the aggregate already has at least one persisted event. */
    public boolean exists(String toolId) {
        return eventStore.findMaxVersionByAggregateId(toolId).isPresent();
    }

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
            // A unique-violation (SQLSTATE 23505) on domain_event can only be the
            // (aggregateId, aggregateVersion) constraint — i.e. a concurrent
            // writer reached this version first. Translate to a typed, retryable
            // signal; rethrow anything else unchanged.
            if (isVersionConflict(e)) {
                throw new AggregateConcurrencyException(aggregateId, version, e);
            }
            throw e;
        }
    }

    /**
     * @return true if the violation is a Postgres unique-violation (SQLSTATE
     *         23505) anywhere in the cause chain — the version constraint.
     */
    private static boolean isVersionConflict(org.springframework.dao.DataIntegrityViolationException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof java.sql.SQLException sql && "23505".equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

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
