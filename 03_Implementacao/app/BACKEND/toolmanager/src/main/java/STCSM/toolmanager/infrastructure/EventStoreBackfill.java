package STCSM.toolmanager.infrastructure;

import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.ToolRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;


/**
 * Application runner responsible for backfilling the Event Store.
 * Ensures that pre-existing tools have an initial genesis event created in the event store.
 * Handles the infrastructure concern of event store data synchronization.
 */
@Component
@Order(100) 
public class EventStoreBackfill implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EventStoreBackfill.class);

    private final ToolRepository toolRepository;
    private final EventSourcedToolRepository toolAggregates;

    /**
     * Constructs the EventStoreBackfill with required repositories.
     *
     * @param toolRepository the repository containing current tool states
     * @param toolAggregates the event-sourced aggregate repository for tools
     */
    public EventStoreBackfill(ToolRepository toolRepository,
                              EventSourcedToolRepository toolAggregates) {
        this.toolRepository = toolRepository;
        this.toolAggregates = toolAggregates;
    }

    /**
     * Executes the backfill process on application startup.
     * Iterates over all tools and creates genesis events for those missing them.
     *
     * @param args the application arguments
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int backfilled = 0;
        for (Tool tool : toolRepository.findAll()) {
            /**
             * Skips tools that already have events in the event store
             */
            if (toolAggregates.exists(tool.getId())) {
                continue;
            }
            
            /**
             * Creates a genesis event to reflect the initial tool registration state
             */
            LocalDateTime at = tool.getLastUpdated() != null ? tool.getLastUpdated() : LocalDateTime.now();
            Tool.ToolStatus status = tool.getStatus() != null ? tool.getStatus() : Tool.ToolStatus.IN_CABINET;
            toolAggregates.appendGenesis(new ToolRegisteredEvent(
                    tool.getId(),
                    tool.getDescription(),
                    status.name(),
                    at
            ));
            backfilled++;
        }
        if (backfilled > 0) {
            log.info("EventStoreBackfill: seeded genesis events for {} pre-existing tools.", backfilled);
        }
    }
}