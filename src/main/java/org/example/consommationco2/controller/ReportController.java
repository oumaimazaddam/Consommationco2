package org.example.consommationco2.controller;

import org.example.consommationco2.service.JasperReportService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "http://localhost:4200")
public class ReportController {

    private final JasperReportService JasperReportService;

    public ReportController(JasperReportService pdfReportService) {
        this.JasperReportService = pdfReportService;
    }

    @GetMapping("/vehicule/{idVehicule}")
    public ResponseEntity<ByteArrayResource> telechargerRapport(@PathVariable String idVehicule) throws Exception {
        byte[] pdfBytes = JasperReportService.genererRapportVehicule(idVehicule);

        ByteArrayResource resource = new ByteArrayResource(pdfBytes);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=rapport_vehicule_" + idVehicule + ".pdf")
                .contentLength(pdfBytes.length)
                .body(resource);
    }
}