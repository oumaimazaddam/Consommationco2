package org.example.consommationco2.service;

import org.example.consommationco2.model.*;
import org.example.consommationco2.util.GeoUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class Co2CalculationService {

    private static final double VITESSE_MAX_PLAUSIBLE = 160.0;


    public List<VehicleCo2Summary> calculateAll(List<Telemetry> cleanData) {
        Map<String, List<Telemetry>> parVehicule = cleanData.stream()
                .filter(t -> t.getIdVehicule() != null && t.getDateReception() != null
                        && t.getLat() != null && t.getLon() != null)
                .collect(Collectors.groupingBy(Telemetry::getIdVehicule));

        List<VehicleCo2Summary> summaries = new ArrayList<>();
        for (Map.Entry<String, List<Telemetry>> entry : parVehicule.entrySet()) {
            summaries.add(calculateForVehicle(entry.getKey(), entry.getValue()));
        }

        summaries.sort(Comparator.comparing(VehicleCo2Summary::getCo2TotalKg).reversed());
        return summaries;
    }

    private VehicleCo2Summary calculateForVehicle(String vehiculeId, List<Telemetry> lignes) {
        lignes.sort(Comparator.comparing(Telemetry::getDateReception));

        double distanceTotaleKm = 0.0;
        int segments = 0;
        int segmentsIgnores = 0;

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
            segments++;
        }

        FuelType fuelType = lignes.stream()
                .map(Telemetry::getType)
                .filter(Objects::nonNull)
                .map(FuelType::fromCode)
                .findFirst()
                .orElse(FuelType.INCONNU);

        double co2TotalKg = distanceTotaleKm * fuelType.getCo2PerKm();

        return VehicleCo2Summary.builder()
                .idVehicule(vehiculeId)
                .distanceTotaleKm(distanceTotaleKm)
                .co2TotalKg(co2TotalKg)
                .fuelType(fuelType)
                .nombreSegments(segments)
                .segmentsIgnores(segmentsIgnores)
                .build();
    }

    // ================== CALCUL PAR CHAUFFEUR (nouveau) ==================

    public List<DriverCo2Summary> calculateAllByDriver(List<Telemetry> cleanData) {
        Map<String, List<Telemetry>> parChauffeur = cleanData.stream()
                .filter(t -> t.getIdChauffeur() != null && !t.getIdChauffeur().isBlank()
                        && !"0".equals(t.getIdChauffeur())
                        && t.getIdVehicule() != null
                        && t.getDateReception() != null
                        && t.getLat() != null && t.getLon() != null)
                .collect(Collectors.groupingBy(Telemetry::getIdChauffeur));

        List<DriverCo2Summary> summaries = new ArrayList<>();
        for (Map.Entry<String, List<Telemetry>> entry : parChauffeur.entrySet()) {
            summaries.add(calculateForDriver(entry.getKey(), entry.getValue()));
        }

        summaries.sort(Comparator.comparing(DriverCo2Summary::getCo2TotalKg).reversed());
        return summaries;
    }

    private DriverCo2Summary calculateForDriver(String chauffeurId, List<Telemetry> lignesChauffeur) {

        Map<String, List<Telemetry>> parVehiculeDuChauffeur = lignesChauffeur.stream()
                .collect(Collectors.groupingBy(Telemetry::getIdVehicule));

        double distanceTotaleKm = 0.0;
        double co2TotalKg = 0.0;
        int segments = 0;
        int segmentsIgnores = 0;
        Set<String> vehiculesConduits = new HashSet<>();

        for (Map.Entry<String, List<Telemetry>> entry : parVehiculeDuChauffeur.entrySet()) {
            String vehiculeId = entry.getKey();
            vehiculesConduits.add(vehiculeId);

            VehicleCo2Summary sousResultat = calculateForVehicle(vehiculeId, entry.getValue());

            distanceTotaleKm += sousResultat.getDistanceTotaleKm();
            co2TotalKg += sousResultat.getCo2TotalKg();
            segments += sousResultat.getNombreSegments();
            segmentsIgnores += sousResultat.getSegmentsIgnores();
        }

        return DriverCo2Summary.builder()
                .idChauffeur(chauffeurId)
                .distanceTotaleKm(distanceTotaleKm)
                .co2TotalKg(co2TotalKg)
                .vehiculesConduits(vehiculesConduits)
                .nombreSegments(segments)
                .segmentsIgnores(segmentsIgnores)
                .build();
    }
    public List<DailyCo2Result> calculateDailyForAllVehicles(List<Telemetry> cleanData) {
        Map<String, List<Telemetry>> parVehicule = cleanData.stream()
                .filter(t -> t.getIdVehicule() != null && t.getDateReception() != null
                        && t.getLat() != null && t.getLon() != null)
                .collect(Collectors.groupingBy(Telemetry::getIdVehicule));

        List<DailyCo2Result> results = new ArrayList<>();

        for (Map.Entry<String, List<Telemetry>> entry : parVehicule.entrySet()) {
            String vehiculeId = entry.getKey();
            List<Telemetry> lignes = entry.getValue();
            lignes.sort(Comparator.comparing(Telemetry::getDateReception));

            FuelType fuelType = lignes.stream()
                    .map(Telemetry::getType).filter(Objects::nonNull)
                    .map(FuelType::fromCode).findFirst().orElse(FuelType.INCONNU);

            // Clé composite : jour + chauffeur (un véhicule peut avoir plusieurs chauffeurs le même jour)
            record JourChauffeur(LocalDate jour, String idChauffeur) {}
            Map<JourChauffeur, Double> distanceParJourChauffeur = new HashMap<>();

            for (int i = 1; i < lignes.size(); i++) {
                Telemetry prev = lignes.get(i - 1);
                Telemetry current = lignes.get(i);

                double dtSeconds = Duration.between(prev.getDateReception(), current.getDateReception()).getSeconds();
                if (dtSeconds <= 0) continue;

                if (prev.getLat() == null || prev.getLon() == null
                        || current.getLat() == null || current.getLon() == null) continue;

                double deltaKm = GeoUtils.haversineDistanceKm(prev.getLat(), prev.getLon(), current.getLat(), current.getLon());

                double vitesseImplicite = deltaKm / (dtSeconds / 3600.0);
                if (vitesseImplicite > 160) continue;

                LocalDate jour = current.getDateReception().toLocalDate();
                String chauffeurId = current.getIdChauffeur() != null && !current.getIdChauffeur().isBlank()
                        && !"0".equals(current.getIdChauffeur())
                        ? current.getIdChauffeur() : "INCONNU";

                JourChauffeur cle = new JourChauffeur(jour, chauffeurId);
                distanceParJourChauffeur.merge(cle, deltaKm, Double::sum);
            }

            distanceParJourChauffeur.forEach((cle, distance) ->
                    results.add(DailyCo2Result.builder()
                            .idVehicule(vehiculeId)
                            .idChauffeur(cle.idChauffeur())
                            .jour(cle.jour())
                            .distanceKm(distance)
                            .co2Kg(distance * fuelType.getCo2PerKm())
                            .build()));
        }

        return results;
    }

}