package org.example.consommationco2.service;

import org.example.consommationco2.model.LocationVisit;
import org.example.consommationco2.model.Telemetry;
import org.example.consommationco2.model.TripDetail;
import org.example.consommationco2.model.VehicleUsageProfile;
import org.example.consommationco2.util.GeoUtils;
import org.example.consommationco2.util.SegmentClassifier;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class VehicleUsageAnalysisService {

    private static final double DUREE_MIN_TRAJET_MINUTES = 2.0; // filtre anti-bruit

    public List<VehicleUsageProfile> analyzeAll(List<Telemetry> data) {
        Map<String, List<Telemetry>> parVehicule = data.stream()
                .filter(t -> t.getIdVehicule() != null && t.getDateReception() != null)
                .collect(Collectors.groupingBy(Telemetry::getIdVehicule));

        List<VehicleUsageProfile> profiles = new ArrayList<>();
        for (Map.Entry<String, List<Telemetry>> entry : parVehicule.entrySet()) {
            profiles.add(analyzeVehicle(entry.getKey(), entry.getValue()));
        }
        return profiles;
    }

    private VehicleUsageProfile analyzeVehicle(String vehiculeId, List<Telemetry> lignes) {
        lignes.sort(Comparator.comparing(Telemetry::getDateReception));

        double tempsConduiteTotal = 0.0;
        double tempsArretTotal = 0.0;

        double dureeTrajetEnCours = 0.0;
        double distanceTrajetEnCours = 0.0;
        boolean enTrainDeRouler = false;
        String localisationDepartTrajet = null;
        LocalDateTime heureDepartTrajet = null;

        Map<String, List<TripDetail>> trajetsParLocalisation = new HashMap<>();

        for (int i = 1; i < lignes.size(); i++) {
            Telemetry prev = lignes.get(i - 1);
            Telemetry current = lignes.get(i);

            double dtMinutes = Duration.between(prev.getDateReception(), current.getDateReception()).getSeconds() / 60.0;
            if (dtMinutes <= 0 || dtMinutes > 60) continue;

            boolean segmentEnConduite = SegmentClassifier.isConduite(prev, current);

            double deltaKm = 0.0;
            if (prev.getLat() != null && prev.getLon() != null
                    && current.getLat() != null && current.getLon() != null) {
                deltaKm = GeoUtils.haversineDistanceKm(prev.getLat(), prev.getLon(), current.getLat(), current.getLon());
            }

            if (segmentEnConduite) {
                tempsConduiteTotal += dtMinutes;

                if (!enTrainDeRouler) {
                    localisationDepartTrajet = prev.getLocalisation();
                    heureDepartTrajet = prev.getDateReception();
                    distanceTrajetEnCours = 0.0;
                }

                dureeTrajetEnCours += dtMinutes;
                distanceTrajetEnCours += deltaKm;
                enTrainDeRouler = true;

            } else {
                tempsArretTotal += dtMinutes;

                if (enTrainDeRouler && dureeTrajetEnCours > 0) {
                    String localisationArrivee = current.getLocalisation();

                    if (dureeTrajetEnCours >= DUREE_MIN_TRAJET_MINUTES
                            && localisationArrivee != null && !localisationArrivee.isBlank()) {

                        double vitesseMoy = dureeTrajetEnCours > 0
                                ? distanceTrajetEnCours / (dureeTrajetEnCours / 60.0)
                                : 0.0;

                        TripDetail trip = TripDetail.builder()
                                .localisationDepart(localisationDepartTrajet != null ? localisationDepartTrajet : "Inconnu")
                                .localisationArrivee(localisationArrivee)
                                .dureeMinutes(dureeTrajetEnCours)
                                .distanceKm(distanceTrajetEnCours)
                                .vitesseMoyenneKmh(vitesseMoy)
                                .heureDepart(heureDepartTrajet)
                                .heureArrivee(current.getDateReception())
                                .build();

                        trajetsParLocalisation
                                .computeIfAbsent(localisationArrivee, k -> new ArrayList<>())
                                .add(trip);
                    }

                    dureeTrajetEnCours = 0.0;
                    distanceTrajetEnCours = 0.0;
                    enTrainDeRouler = false;
                    localisationDepartTrajet = null;
                }
            }
        }

        List<LocationVisit> topLocalisations = trajetsParLocalisation.entrySet().stream()
                .map(e -> buildLocationVisit(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(LocationVisit::getDistanceTotaleKm).reversed())
                .limit(10)
                .collect(Collectors.toList());

        return VehicleUsageProfile.builder()
                .idVehicule(vehiculeId)
                .tempsConduiteMinutes(tempsConduiteTotal)
                .tempsArretMinutes(tempsArretTotal)
                .topLocalisations(topLocalisations)
                .build();
    }

    private LocationVisit buildLocationVisit(String localisation, List<TripDetail> trajets) {
        double distanceTotale = trajets.stream().mapToDouble(TripDetail::getDistanceKm).sum();
        double dureeTotaleMinutes = trajets.stream().mapToDouble(TripDetail::getDureeMinutes).sum();
        double vitesseMoyenne = dureeTotaleMinutes > 0 ? distanceTotale / (dureeTotaleMinutes / 60.0) : 0.0;

        return LocationVisit.builder()
                .localisation(localisation)
                .nombreVisites(trajets.size())
                .tempsConduiteTotalMinutes(dureeTotaleMinutes)
                .distanceTotaleKm(distanceTotale)
                .vitesseMoyenneKmh(vitesseMoyenne)
                .trajets(trajets)
                .build();
    }
}