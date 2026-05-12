package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.*;
import STCSM.toolmanager.service.CabinetService;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.dto.CabinetOpenEventDTO;
import STCSM.toolmanager.dto.CabinetLockResultDTO;
import STCSM.toolmanager.dto.ClearanceReportDTO;
import STCSM.toolmanager.cqrs.command.ProcessCabinetCloseCommand;
import STCSM.toolmanager.cqrs.handler.CommandHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/cabinets")
public class CabinetController {

    private static final Logger log = LoggerFactory.getLogger(CabinetController.class);

    private final CabinetService cabinetService;
    private final CommandHandler commandHandler;

    public CabinetController(CabinetService cabinetService,
                             CommandHandler commandHandler) {
        this.cabinetService = cabinetService;
        this.commandHandler = commandHandler;
    }

    @GetMapping
    public List<Cabinet> getAll() { return cabinetService.getAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Cabinet> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(cabinetService.getById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public Cabinet create(@RequestBody Cabinet cabinet) { return cabinetService.create(cabinet); }

    @PutMapping("/{id}")
    public ResponseEntity<Cabinet> update(@PathVariable String id, @RequestBody Cabinet updated) {
        try {
            return ResponseEntity.ok(cabinetService.update(id, updated));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        try {
            cabinetService.delete(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * PUT /cabinets/{id}/lock
     *
     * 1. Muda networkStatus para OFFLINE na BD.
     * 2. Se o armário tiver ipAddress definido, envia PUT http://{ip}:5000/lock
     *    ao simulador/Raspberry Pi para trancagem física remota.
     * 3. Retorna o cabinet atualizado com informação sobre o resultado remoto.
     */
    @PutMapping("/{id}/lock")
    public ResponseEntity<CabinetLockResultDTO> lock(@PathVariable String id) {
        try {
            return ResponseEntity.ok(cabinetService.lockCabinet(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/events/open")
    public ResponseEntity<String> cabinetOpened(
            @PathVariable String id,
            @RequestBody CabinetOpenEventDTO event) {

        return ResponseEntity.ok("Cabinet " + id + " opened by " + event.getCollaboratorId());
    }
    @PostMapping("/{id}/events/close")
    public ResponseEntity<String> cabinetClosed(
            @PathVariable String id,
            @RequestBody CabinetCloseEventDTO event) {

        try {
            ProcessCabinetCloseCommand command = new ProcessCabinetCloseCommand(id, event);
            commandHandler.handle(command);
            return ResponseEntity.accepted().body("Cabinet " + id + " close event accepted for processing.");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.warn("Concurrency conflict for cabinet {}: {}", id, e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Concurrency conflict detected. Please retry.");
        } catch (Exception e) {
            log.error("Error processing close event for cabinet {}", id, e);
            return ResponseEntity.internalServerError().body("Failed to process event.");
        }
    }

    @PostMapping("/{id}/heartbeat")
    public ResponseEntity<Void> heartbeat(@PathVariable String id) {
        try {
            cabinetService.registerHeartbeat(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /cabinets/{id}/clearance-report
     * Verifica se todas as ferramentas alocadas ao armário estão IN_CABINET.
     */
    @GetMapping("/{id}/clearance-report")
    public ResponseEntity<ClearanceReportDTO> clearanceReport(@PathVariable String id) {
        try {
            return ResponseEntity.ok(cabinetService.generateClearanceReport(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
