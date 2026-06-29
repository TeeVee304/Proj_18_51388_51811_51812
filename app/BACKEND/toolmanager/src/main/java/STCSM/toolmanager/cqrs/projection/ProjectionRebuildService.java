package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.cqrs.event.EventTypeRegistry;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.cqrs.projector.InventoryProjector;
import STCSM.toolmanager.model.DomainEvent;
import STCSM.toolmanager.repository.EventStoreRepository;
import STCSM.toolmanager.repository.LoanRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Rebuilds the inventory read model by replaying the entire Event Store.
 * <p>
 * This is the proof that the Event Store is the source of truth: the derived
 * loan/tool-status read model can be discarded and reconstructed solely from the
 * persisted events. Loans are wiped and re-derived; tool rows are upserted in
 * place (their identity/description is preserved, status is re-derived) so that
 * foreign keys from other tables remain valid.
 */
@Service
public class ProjectionRebuildService {

    private static final Logger log = LoggerFactory.getLogger(ProjectionRebuildService.class);

    private final EventStoreRepository eventStore;
    private final EventTypeRegistry eventTypeRegistry;
    private final ObjectMapper objectMapper;
    private final InventoryProjector inventoryProjector;
    private final LoanRepository loanRepository;

    public ProjectionRebuildService(EventStoreRepository eventStore,
                                    EventTypeRegistry eventTypeRegistry,
                                    ObjectMapper objectMapper,
                                    InventoryProjector inventoryProjector,
                                    LoanRepository loanRepository) {
        this.eventStore = eventStore;
        this.eventTypeRegistry = eventTypeRegistry;
        this.objectMapper = objectMapper;
        this.inventoryProjector = inventoryProjector;
        this.loanRepository = loanRepository;
    }

    /**
     * Wipes and rebuilds the inventory read model from the full event history.
     *
     * @return A summary of how many events were read and applied.
     */
    @Transactional
    public RebuildResult rebuild() {
        log.warn("Projection rebuild started: wiping loan read model and replaying event store.");
        loanRepository.deleteAllInBatch();

        List<DomainEvent> all = eventStore.findAllByOrderByIdAsc();
        long read = 0;
        long applied = 0;
        for (DomainEvent de : all) {
            read++;
            Class<? extends DomainEventPayload> type = eventTypeRegistry.resolveOrNull(de.getEventType());
            if (type == null) {
                continue; // not part of a rebuildable aggregate
            }
            DomainEventPayload event = deserialize(de, type);
            dispatch(event);
            applied++;
        }
        log.warn("Projection rebuild finished: {} events read, {} applied.", read, applied);
        return new RebuildResult(read, applied);
    }

    private void dispatch(DomainEventPayload event) {
        if (event instanceof ToolRegisteredEvent e) {
            inventoryProjector.applyRegistered(e);
        } else if (event instanceof ToolWithdrawnEvent e) {
            inventoryProjector.applyWithdrawn(e);
        } else if (event instanceof ToolReturnedEvent e) {
            inventoryProjector.applyReturned(e);
        }
    }

    private DomainEventPayload deserialize(DomainEvent de, Class<? extends DomainEventPayload> type) {
        try {
            return objectMapper.readValue(de.getPayload(), type);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException(
                    "Rebuild failed deserializing event " + de.getEventType() + " (id=" + de.getId() + ")", e);
        }
    }

    /**
     * Summary of a rebuild run.
     *
     * @param eventsRead    Total events scanned from the store.
     * @param eventsApplied Events that matched a rebuildable aggregate and were applied.
     */
    public record RebuildResult(long eventsRead, long eventsApplied) {}
}
