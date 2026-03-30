package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.ToolRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tools")
public class ToolController {

    private final ToolRepository toolRepository;

    public ToolController(ToolRepository toolRepository) {
        this.toolRepository = toolRepository;
    }

    @GetMapping
    public List<Tool> getTools() {
        return toolRepository.findAll();
    }

    @PostMapping
    public Tool createTool(@RequestBody Tool tool) {
        return toolRepository.save(tool);
    }
}