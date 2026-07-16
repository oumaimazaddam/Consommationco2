package org.example.consommationco2.service;

import org.example.consommationco2.ml.AnomalyDetectionService;
import org.example.consommationco2.model.*;
import org.example.consommationco2.repository.DailyCo2ResultRepository;
import org.example.consommationco2.repository.DriverCo2ResultRepository;
import org.example.consommationco2.repository.VehicleCo2ResultRepository;
import org.example.consommationco2.repository.VehiclePositionRepository;
import org.example.consommationco2.repository.VehicleUsageResultRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PipelineOrchestrationService {

    private final TelemetryLoaderService loaderService;
    private final AnomalyDetectionService anomalyDetectionService;
    private final DataCorrectionService dataCorrectionService;
    private final Co2CalculationService co2CalculationService;
    private final VehicleUsageAnalysisService usageAnalysisService;
    private final VehicleDistanceCalculationService distanceCalculationService; // ✅ ajouté
    private final VehicleCo2ResultRepository co2ResultRepository;
    private final VehicleUsageResultRepository usageResultRepository;
    private final DriverCo2ResultRepository driverCo2ResultRepository;
    private final DailyCo2ResultRepository dailyCo2ResultRepository;
    private final VehiclePositionRepository positionRepository;
    private final DocumentIndexingService documentIndexingService;
    public PipelineOrchestrationService(TelemetryLoaderService loaderService,
                                        AnomalyDetectionService anomalyDetectionService,
                                        DataCorrectionService dataCorrectionService,
                                        Co2CalculationService co2CalculationService,
                                        VehicleUsageAnalysisService usageAnalysisService,
                                        VehicleDistanceCalculationService distanceCalculationService, // ✅ ajouté
                                        VehicleCo2ResultRepository co2ResultRepository,
                                        VehicleUsageResultRepository usageResultRepository,
                                        DriverCo2ResultRepository driverCo2ResultRepository,
                                        DailyCo2ResultRepository dailyCo2ResultRepository,
                                        VehiclePositionRepository positionRepository,
                                        DocumentIndexingService documentIndexingService) {
        this.loaderService = loaderService;
        this.anomalyDetectionService = anomalyDetectionService;
        this.dataCorrectionService = dataCorrectionService;
        this.co2CalculationService = co2CalculationService;
        this.usageAnalysisService = usageAnalysisService;
        this.distanceCalculationService = distanceCalculationService; // ✅ ajouté
        this.co2ResultRepository = co2ResultRepository;
        this.usageResultRepository = usageResultRepository;
        this.driverCo2ResultRepository = driverCo2ResultRepository;
        this.dailyCo2ResultRepository = dailyCo2ResultRepository;
        this.positionRepository = positionRepository;
        this.documentIndexingService = documentIndexingService;
    }

    public void runFullPipelineAndPersist(String csvPath, int maxLines) throws Exception {
        List<Telemetry> data = loaderService.loadFromCsvSample(csvPath, maxLines);

        anomalyDetectionService.markAnomalies(data, 0.05);
        List<Telemetry> cleanData = dataCorrectionService.correctDataset(data);

        LocalDateTime now = LocalDateTime.now();

        // --- Calcul CO2 véhicules ---
        List<VehicleCo2Summary> co2Summaries = co2CalculationService.calculateAll(cleanData);

        // --- Calcul distance/vitesse véhicules (pour croiser avec CO2) ---
        List<VehicleDistanceSummary> distanceSummaries = distanceCalculationService.calculateAll(cleanData);
        System.out.println("Distance summaries calculés : " + distanceSummaries.size());
        distanceSummaries.stream().limit(3).forEach(d ->
                System.out.println("  " + d.getIdVehicule() + " -> vitesse=" + d.getVitesseMoyenneKmh()));
        Map<String, VehicleDistanceSummary> distanceMap = distanceSummaries.stream()
                .collect(Collectors.toMap(VehicleDistanceSummary::getIdVehicule, d -> d));

        co2ResultRepository.deleteAll();

        List<VehicleCo2Result> co2Results = co2Summaries.stream()
                .map(s -> {
                    VehicleDistanceSummary d = distanceMap.get(s.getIdVehicule());
                    return VehicleCo2Result.builder()
                            .idVehicule(s.getIdVehicule())
                            .distanceKm(s.getDistanceTotaleKm())
                            .co2Kg(s.getCo2TotalKg())
                            .vitesseMoyenneKmh(d != null ? d.getVitesseMoyenneKmh() : 0.0)
                            .vitesseMaxKmh(d != null ? d.getVitesseMaxKmh() : 0.0)
                            .typeCarburant(s.getFuelType().name())
                            .nombreSegments(s.getNombreSegments())
                            .segmentsIgnores(s.getSegmentsIgnores())
                            .calculeLe(now)
                            .build();
                })
                .toList();
        co2ResultRepository.saveAll(co2Results);

        // --- Analyse d'usage véhicules ---
        List<VehicleUsageProfile> usageProfiles = usageAnalysisService.analyzeAll(cleanData);
        usageResultRepository.deleteAll();

        List<VehicleUsageResult> usageResults = usageProfiles.stream()
                .map(p -> {
                    LocationVisit top = p.getTopLocalisations().isEmpty() ? null : p.getTopLocalisations().get(0);
                    return VehicleUsageResult.builder()
                            .idVehicule(p.getIdVehicule())
                            .tempsConduiteMinutes(p.getTempsConduiteMinutes())
                            .tempsArretMinutes(p.getTempsArretMinutes())
                            .topLocalisation(top != null ? top.getLocalisation() : null)
                            .topLocalisationVisites(top != null ? top.getNombreVisites() : 0)
                            .calculeLe(now)
                            .build();
                })
                .toList();
        usageResultRepository.saveAll(usageResults);

        // --- Calcul + persistance CO2 chauffeurs ---
        List<DriverCo2Summary> driverSummaries = co2CalculationService.calculateAllByDriver(cleanData);
        driverCo2ResultRepository.deleteAll();

        List<DriverCo2Result> driverResults = driverSummaries.stream()
                .map(s -> DriverCo2Result.builder()
                        .idChauffeur(s.getIdChauffeur())
                        .distanceKm(s.getDistanceTotaleKm())
                        .co2Kg(s.getCo2TotalKg())
                        .vehiculesConduits(String.join(",", s.getVehiculesConduits()))
                        .nombreSegments(s.getNombreSegments())
                        .segmentsIgnores(s.getSegmentsIgnores())
                        .calculeLe(now)
                        .build())
                .toList();
        driverCo2ResultRepository.saveAll(driverResults);

        // --- Calcul + persistance CO2 quotidien ---
        List<DailyCo2Result> dailyResults = co2CalculationService.calculateDailyForAllVehicles(cleanData);
        dailyCo2ResultRepository.deleteAll();
        dailyCo2ResultRepository.saveAll(dailyResults);

        // --- Persistance des positions GPS (échantillonnées pour rester léger) ---
        positionRepository.deleteAll();

        Map<String, List<Telemetry>> parVehiculePos = cleanData.stream()
                .filter(t -> t.getIdVehicule() != null && t.getDateReception() != null
                        && t.getLat() != null && t.getLon() != null)
                .collect(Collectors.groupingBy(Telemetry::getIdVehicule));

        List<VehiclePosition> positions = new ArrayList<>();
        int echantillonnage = 5;

        for (List<Telemetry> lignes : parVehiculePos.values()) {
            lignes.sort(Comparator.comparing(Telemetry::getDateReception));
            for (int i = 0; i < lignes.size(); i += echantillonnage) {
                Telemetry t = lignes.get(i);
                positions.add(VehiclePosition.builder()
                        .idVehicule(t.getIdVehicule())
                        .lat(t.getLat())
                        .lon(t.getLon())
                        .vitesse(t.getVitesse())
                        .dateReception(t.getDateReception())
                        .build());
            }
        }
        positionRepository.saveAll(positions);
        documentIndexingService.reindexerTout(cleanData);
        System.out.println("Pipeline terminé : " + co2Results.size() + " véhicules CO2, "
                + usageResults.size() + " profils d'usage, "
                + driverResults.size() + " chauffeurs, "
                + dailyResults.size() + " entrées quotidiennes, "
                + positions.size() + " positions GPS persistées.");
    }
}