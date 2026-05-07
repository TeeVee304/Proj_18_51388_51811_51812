package STCSM.toolmanager.cqrs.handler;

import STCSM.toolmanager.cqrs.command.ProcessCabinetCloseCommand;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.model.DomainEvent;
import STCSM.toolmanager.repository.EventStoreRepository;
import STCSM.toolmanager.repository.ToolRepository;
import STCSM.toolmanager.repository.CollaboratorRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class CabinetCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(CabinetCommandHandler.class);

    private final EventStoreRepository eventStoreRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    
    // We only use these repositories for validation in the Command Handler
    private final CabinetRepository cabinetRepository;
    private final CollaboratorRepository collaboratorRepository;
    private final ToolRepository toolRepository;

    public CabinetCommandHandler(EventStoreRepository eventStoreRepository,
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
                    // Tool was withdrawn
                    ToolWithdrawnEvent withdrawnEvent = new ToolWithdrawnEvent(
                            toolStatus.getToolId(),
                            cabinetId,
                            eventDTO.getCollaboratorId(),
                            now
                    );
                    
                    // Optimistic Concurrency Control
                    Long currentVersion = eventStoreRepository.findMaxVersionByAggregateId(toolStatus.getToolId()).orElse(0L);

                    // Persist to Event Store
                    String payload = objectMapper.writeValueAsString(withdrawnEvent);
                    DomainEvent domainEvent = new DomainEvent(toolStatus.getToolId(), currentVersion + 1, "ToolWithdrawnEvent", payload, now);
                    eventStoreRepository.save(domainEvent);
                    
                    // Publish for projectors
                    eventPublisher.publishEvent(withdrawnEvent);
                    log.info("Appended and published ToolWithdrawnEvent for tool {}", toolStatus.getToolId());

                } else {
                    // Tool was returned (or remained in cabinet)
                    // In a more complex system, we'd check if it was previously withdrawn.
                    // For now, we assume if it's marked as present, we generate a return event 
                    // and the projector will handle idempotency (e.g. ignore if already returned).
                    ToolReturnedEvent returnedEvent = new ToolReturnedEvent(
                            toolStatus.getToolId(),
                            cabinetId,
                            eventDTO.getCollaboratorId(),
                            now
                    );

                    // Optimistic Concurrency Control
                    Long currentVersion = eventStoreRepository.findMaxVersionByAggregateId(toolStatus.getToolId()).orElse(0L);

                    // Persist to Event Store
                    String payload = objectMapper.writeValueAsString(returnedEvent);
                    DomainEvent domainEvent = new DomainEvent(toolStatus.getToolId(), currentVersion + 1, "ToolReturnedEvent", payload, now);
                    eventStoreRepository.save(domainEvent);

                    // Publish for projectors
                    eventPublisher.publishEvent(returnedEvent);
                    log.info("Appended and published ToolReturnedEvent for tool {}", toolStatus.getToolId());
                }
            } catch (Exception e) {
                log.error("Failed to process event for tool {}", toolStatus.getToolId(), e);
            }
        }
    }
}
