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
 * One-time / idempotent migration that seeds a genesis {@link ToolRegisteredEvent}
 * for any tool that exists in the read model but has no event stream yet.
 * <p>
 * Tools predating the move to Event Sourcing (e.g. inserted via {@code seed_data.sql})
 * have a row in {@code tool} but no events. Without a genesis fact a from-zero
 * projection rebuild could not reconstruct them. This runner back-fills that
 * fact from the tool's current state. It only appends when no events exist for a
 * tool, so it is safe to run on every startup.
 */
@Component
@Order(100) // after DataInitializer
public class EventStoreBackfill implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EventStoreBackfill.class);

    private final ToolRepository toolRepository;
    private final EventSourcedToolRepository toolAggregates;

    public EventStoreBackfill(ToolRepository toolRepository,
                              EventSourcedToolRepository toolAggregates) {
        this.toolRepository = toolRepository;
        this.toolAggregates = toolAggregates;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int backfilled = 0;
        for (Tool tool : toolRepository.findAll()) {
            if (toolAggregates.exists(tool.getId())) {
                continue;
            }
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
