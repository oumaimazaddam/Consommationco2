package org.example.consommationco2.controller;

import org.example.consommationco2.service.PipelineOrchestrationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pipeline")
@CrossOrigin(origins = "http://localhost:4200")
public class PipelineController {

    private final PipelineOrchestrationService orchestrationService;

    public PipelineController(PipelineOrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    @PostMapping("/run")
    public String runPipeline(@RequestParam(defaultValue = "50000") int maxLines) throws Exception {
        String path = "src/main/resources/data/co.csv";
        orchestrationService.runFullPipelineAndPersist(path, maxLines);
        return "Pipeline exécuté avec succès sur " + maxLines + " lignes.";
    }
}