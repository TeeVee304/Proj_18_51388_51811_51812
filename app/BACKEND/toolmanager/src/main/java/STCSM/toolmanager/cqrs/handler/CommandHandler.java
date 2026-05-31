package STCSM.toolmanager.cqrs.handler;

import STCSM.toolmanager.cqrs.command.CabinetCloseCommand;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.model.DomainEvent;
import STCSM.toolmanager.repository.EventStoreRepository;
import STCSM.toolmanager.service.CabinetService;
import STCSM.toolmanager.service.EmployeeService;
import STCSM.toolmanager.service.ToolService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Handles CQRS commands for the tool manager domain.
 */
@Service
public class CommandHandler {

    private static final Logger log = LoggerFactory.getLogger(CommandHandler.class);

    private final EventStoreRepository eventStoreRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    
    private final CabinetService cabinetService;
    private final EmployeeService employeeService;
    private final ToolService toolService;

    /**
     * Constructs the CommandHandler with necessary dependencies.
     *
     * @param eventStoreRepository Repository for storing events.
     * @param eventPublisher Publisher for domain events.
     * @param objectMapper Mapper for JSON serialization.
     * @param cabinetService Service for cabinet operations.
     * @param employeeService Service for employee operations.
     * @param toolService Service for tool operations.
     */
    public CommandHandler(EventStoreRepository eventStoreRepository,
                          ApplicationEventPublisher eventPublisher,
                          ObjectMapper objectMapper,
                          CabinetService cabinetService,
                          EmployeeService employeeService,
                          ToolService toolService) {
        this.eventStoreRepository = eventStoreRepository;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
        this.cabinetService = cabinetService;
        this.employeeService = employeeService;
        this.toolService = toolService;
    }

    /**
     * Handles the cabinet close command by validating and generating domain events.
     *
     * @param command The command containing details about the closed cabinet.
     */
    @Transactional
    public void handle(CabinetCloseCommand command) {
        String cabinetId = command.cabinetId();
        CabinetCloseEventDTO eventDTO = command.eventDTO();

        // 1. Validate
        if (!cabinetService.exists(cabinetId)) {
            throw new IllegalArgumentException("Cabinet not found: " + cabinetId);
        }
        if (!employeeService.exists(eventDTO.getEmployeeId())) {
            throw new IllegalArgumentException("Employee not found: " + eventDTO.getEmployeeId());
        }

        LocalDateTime now = LocalDateTime.now();

        // 2. Process tools and generate events
        for (CabinetCloseEventDTO.ToolStatusDTO toolStatus : eventDTO.getTools()) {
            if (!toolService.exists(toolStatus.getToolId())) {
                log.warn("Tool ID {} does not exist. Skipping.", toolStatus.getToolId());
                continue;
            }

            try {
                if (!toolStatus.isPresent()) {
                    ToolWithdrawnEvent withdrawnEvent = new ToolWithdrawnEvent(
                            toolStatus.getToolId(),
                            cabinetId,
                            eventDTO.getEmployeeId(),
                            now
                    );
                    saveAndPublish(toolStatus.getToolId(), withdrawnEvent, "ToolWithdrawnEvent", now);
                } else {
                    ToolReturnedEvent returnedEvent = new ToolReturnedEvent(
                            toolStatus.getToolId(),
                            cabinetId,
                            eventDTO.getEmployeeId(),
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
