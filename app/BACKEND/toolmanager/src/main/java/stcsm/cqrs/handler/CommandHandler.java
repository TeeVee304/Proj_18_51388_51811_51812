package stcsm.cqrs.handler;

import stcsm.cqrs.command.ProcessCabinetCloseCommand;
import stcsm.cqrs.event.ToolReturnedEvent;
import stcsm.cqrs.event.ToolWithdrawnEvent;
import stcsm.dto.CabinetCloseEventDTO;
import stcsm.model.DomainEvent;
import stcsm.repository.EventStoreRepository;
import stcsm.repository.ToolRepository;
import stcsm.repository.CollaboratorRepository;
import stcsm.repository.CabinetRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class CommandHandler {

    private static final Logger log = LoggerFactory.getLogger(CommandHandler.class);

    private final EventStoreRepository eventStoreRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    
    // We only use these repositories for validation in the Command Handler
    private final CabinetRepository cabinetRepository;
    private final CollaboratorRepository collaboratorRepository;
    private final ToolRepository toolRepository;

    public CommandHandler(EventStoreRepository eventStoreRepository,
                          ApplicationEventPublisher eventPublisher,
                          ObjectMapper objectMapper,
                          CabinetRepository cabinetRepository,
                          CollaboratorRepository collaboratorRepository,
                          ToolRepository toolRepository) {
        this.eventStoreRepository = eventStoreRepository;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
        this.cabinetRepository = cabinetRepository;
        this.collaboratorRepository = collaboratorRepository;
        this.toolRepository = toolRepository;
    }

    @Transactional
    public void handle(ProcessCabinetCloseCommand command) {
        String cabinetId = command.cabinetId();
        CabinetCloseEventDTO eventDTO = command.eventDTO();

        // 1. Validate
        if (!cabinetRepository.existsById(cabinetId)) {
            throw new IllegalArgumentException("Cabinet not found: " + cabinetId);
        }
        if (!collaboratorRepository.existsById(eventDTO.getCollaboratorId())) {
            throw new IllegalArgumentException("Collaborator not found: " + eventDTO.getCollaboratorId());
        }

        LocalDateTime now = LocalDateTime.now();

        // 2. Process tools and generate events
        for (CabinetCloseEventDTO.ToolStatusDTO toolStatus : eventDTO.getTools()) {
            if (!toolRepository.existsById(toolStatus.getToolId())) {
                log.warn("Tool ID {} does not exist. Skipping.", toolStatus.getToolId());
                continue;
            }

            try {
                if (!toolStatus.isPresent()) {
                    ToolWithdrawnEvent withdrawnEvent = new ToolWithdrawnEvent(
                            toolStatus.getToolId(),
                            cabinetId,
                            eventDTO.getCollaboratorId(),
                            now
                    );
                    saveAndPublish(toolStatus.getToolId(), withdrawnEvent, "ToolWithdrawnEvent", now);
                } else {
                    ToolReturnedEvent returnedEvent = new ToolReturnedEvent(
                            toolStatus.getToolId(),
                            cabinetId,
                            eventDTO.getCollaboratorId(),
                            now
                    );
                    saveAndPublish(toolStatus.getToolId(), returnedEvent, "ToolReturnedEvent", now);
                }
            } catch (Exception e) {
                log.error("Failed to process event for tool {}", toolStatus.getToolId(), e);
            }
        }
    }

    private <T> void saveAndPublish(String aggregateId, T eventPayload, String eventType, LocalDateTime timestamp) {
        try {
            Long currentVersion = eventStoreRepository.findMaxVersionByAggregateId(aggregateId).orElse(0L);
            String payloadJson = objectMapper.writeValueAsString(eventPayload);
            DomainEvent domainEvent = new DomainEvent(aggregateId, currentVersion + 1, eventType, payloadJson, timestamp);
            
            eventStoreRepository.save(domainEvent);
            eventPublisher.publishEvent(eventPayload);
            
            log.info("Appended and published {} for tool {}", eventType, aggregateId);
        } catch (Exception e) {
            log.error("Failed to process {} for tool {}", eventType, aggregateId, e);
            throw new RuntimeException("Event serialization/persistence failed", e);
        }
    }
}
