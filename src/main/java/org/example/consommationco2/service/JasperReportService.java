package org.example.consommationco2.service;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.example.consommationco2.model.*;
import org.example.consommationco2.repository.VehicleCo2ResultRepository;
import org.example.consommationco2.repository.VehiclePositionRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class JasperReportService {

    private final VehicleCo2ResultRepository co2Repository;
    private final VehiclePositionRepository positionRepository;
    private final AiRecommendationService aiRecommendationService;
    private final TrajectImageService trajectImageService;

    public JasperReportService(VehicleCo2ResultRepository co2Repository,
                               VehiclePositionRepository positionRepository,
                               AiRecommendationService aiRecommendationService,
                               TrajectImageService trajectImageService) {
        this.co2Repository = co2Repository;
        this.positionRepository = positionRepository;
        this.aiRecommendationService = aiRecommendationService;
        this.trajectImageService = trajectImageService;
    }

    public byte[] genererRapportVehicule(String idVehicule) throws Exception {
        VehicleCo2Result vehicule = co2Repository.findAll().stream()
                .filter(v -> v.getIdVehicule().equals(idVehicule))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Véhicule introuvable"));

        List<VehiclePosition> positions = positionRepository.findByIdVehiculeOrderByDateReceptionAsc(idVehicule);

        String recommandation = aiRecommendationService.genererRecommandation(vehicule);

        File imageTemp = File.createTempFile("trajet_" + idVehicule, ".png");
        trajectImageService.dessinerTrajet(positions, imageTemp);

        VehicleReportData data = VehicleReportData.builder()
                .idVehicule(vehicule.getIdVehicule())
                .distanceKm(vehicule.getDistanceKm())
                .co2Kg(vehicule.getCo2Kg())
                .typeCarburant(vehicule.getTypeCarburant())
                .vitesseMoyenneKmh(vehicule.getVitesseMoyenneKmh())
                .nombreSegments(vehicule.getNombreSegments())
                .segmentsIgnores(vehicule.getSegmentsIgnores())
                .recommandationIA(recommandation)
                .cheminImageTrajet(imageTemp.getAbsolutePath())
                .build();

        InputStream reportStream = new ClassPathResource("reports/vehicule_report.jrxml").getInputStream();
        JasperReport jasperReport = JasperCompileManager.compileReport(reportStream);

        String dateAujourdhui = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        Map<String, Object> parametres = new HashMap<>();
        parametres.put("cheminImageTrajet", imageTemp.getAbsolutePath());
        parametres.put("dateGeneration", dateAujourdhui); // ✅ AJOUTÉ

        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(List.of(data));

        JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parametres, dataSource);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JasperExportManager.exportReportToPdfStream(jasperPrint, out);

        imageTemp.delete();
        return out.toByteArray();
    }
}