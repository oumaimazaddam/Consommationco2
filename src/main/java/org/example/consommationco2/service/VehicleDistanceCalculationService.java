package org.example.consommationco2.service;

import org.example.consommationco2.model.Telemetry;
import org.example.consommationco2.model.VehicleDistanceSummary;
import org.example.consommationco2.util.GeoUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class VehicleDistanceCalculationService {

    private static final double VITESSE_MAX_PLAUSIBLE = 160.0;

    public List<VehicleDistanceSummary> calculateAll(List<Telemetry> cleanData) {
        Map<String, List<Telemetry>> parVehicule = cleanData.stream()
                .filter(t -> t.getIdVehicule() != null
                        && t.getDateReception() != null
                        && t.getLat() != null && t.getLon() != null)
                .collect(Collectors.groupingBy(Telemetry::getIdVehicule));

        List<VehicleDistanceSummary> results = new ArrayList<>();
        for (Map.Entry<String, List<Telemetry>> entry : parVehicule.entrySet()) {
            results.add(calculateForVehicle(entry.getKey(), entry.getValue()));
        }

        results.sort(Comparator.comparing(VehicleDistanceSummary::getDistanceTotaleKm).reversed());
        return results;
    }

    private VehicleDistanceSummary calculateForVehicle(String vehiculeId, List<Telemetry> lignes) {
        lignes.sort(Comparator.comparing(Telemetry::getDateReception));

        double distanceTotaleKm = 0.0;
        double tempsConduiteHeures = 0.0;
        double vitesseMax = 0.0;

        int segments = 0;
        int segmentsIgnores = 0;

        double kmDebut = lignes.get(0).getKilometrage() / 1000.0;
        double kmFin = lignes.get(lignes.size() - 1).getKilometrage() / 1000.0;

        for (int i = 1; i < lignes.size(); i++) {
            Telemetry prev = lignes.get(i - 1);
            Telemetry current = lignes.get(i);

            double dtSeconds = Duration.between(prev.getDateReception(), current.getDateReception()).getSeconds();
            if (dtSeconds <= 0) continue;

            if (prev.getLat() == null || prev.getLon() == null
                    || current.getLat() == null || current.getLon() == null) {
                segmentsIgnores++;
                continue;
            }

            double deltaKm = GeoUtils.haversineDistanceKm(prev.getLat(), prev.getLon(), current.getLat(), current.getLon());
            double vitesseImplicite = deltaKm / (dtSeconds / 3600.0);

            if (vitesseImplicite > VITESSE_MAX_PLAUSIBLE) { segmentsIgnores++; continue; }

            distanceTotaleKm += deltaKm;
            tempsConduiteHeures += dtSeconds / 3600.0;
            vitesseMax = Math.max(vitesseMax, vitesseImplicite);
            segments++;
        }
        double vitesseMoyenne = tempsConduiteHeures > 0 ? distanceTotaleKm / tempsConduiteHeures : 0.0;

        return VehicleDistanceSummary.builder()
                .idVehicule(vehiculeId)
                .kilometrageDebut(kmDebut)
                .kilometrageFin(kmFin)
                .distanceTotaleKm(distanceTotaleKm)
                .vitesseMoyenneKmh(vitesseMoyenne)
                .vitesseMaxKmh(vitesseMax)
                .nombreSegments(segments)
                .segmentsIgnores(segmentsIgnores)
                .build();
    }
}