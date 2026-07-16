package org.example.consommationco2.service;

import org.example.consommationco2.model.Telemetry;
import org.example.consommationco2.util.GeoUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DataCorrectionService {

    public List<Telemetry> correctDataset(List<Telemetry> rawData) {
        Map<String, List<Telemetry>> parVehicule = rawData.stream()
                .filter(t -> t.getIdVehicule() != null && t.getDateReception() != null)
                .collect(Collectors.groupingBy(Telemetry::getIdVehicule));

        List<Telemetry> corrected = new ArrayList<>();
        int totalCorrections = 0;
        int statisticalOnlyCorrections = 0;

        for (List<Telemetry> lignes : parVehicule.values()) {
            lignes.sort(Comparator.comparing(Telemetry::getDateReception));

            for (int i = 0; i < lignes.size(); i++) {
                Telemetry t = lignes.get(i);
                Telemetry prev = i > 0 ? lignes.get(i - 1) : null;
                Telemetry next = i < lignes.size() - 1 ? lignes.get(i + 1) : null;

                boolean ruleCorrected = applyCorrections(t, prev, next);

                // Si Isolation Forest l'a flaguée MAIS qu'aucune règle métier ne l'a corrigée,
                // on applique une correction générique de repli (interpolation vitesse/rpm/fuel).
                if (t.isStatisticalAnomaly() && !ruleCorrected) {
                    applyFallbackCorrection(t, prev, next);
                    statisticalOnlyCorrections++;
                    ruleCorrected = true;
                }

                if (ruleCorrected) totalCorrections++;
                corrected.add(t);
            }
        }

        System.out.println("Lignes corrigées (règles métier)      : "
                + (totalCorrections - statisticalOnlyCorrections));
        System.out.println("Lignes corrigées (repli Isolation Forest) : " + statisticalOnlyCorrections);
        System.out.println("Total corrigé : " + totalCorrections + " / " + rawData.size()
                + " (" + String.format("%.2f", 100.0 * totalCorrections / rawData.size()) + "%)");

        return corrected;
    }
    private boolean applyCorrections(Telemetry t, Telemetry prev, Telemetry next) {
        boolean corrected = false;

        // 1. GPS invalide -> dernière position connue
        if (isInvalidGps(t) && prev != null && !isInvalidGps(prev)) {
            t.setLat(prev.getLat());
            t.setLon(prev.getLon());
            corrected = true;
        }

        // 2. Vitesse incohérente -> Sécurisation du calcul de la vitesse effective
        // Règle 2, remplace le calcul de vitesseEffective :
        if (prev != null && prev.getLat() != null && prev.getLon() != null
                && t.getLat() != null && t.getLon() != null) {
            double dtSeconds = Duration.between(prev.getDateReception(), t.getDateReception()).getSeconds();
            if (dtSeconds > 5) {
                double deltaKm = GeoUtils.haversineDistanceKm(prev.getLat(), prev.getLon(), t.getLat(), t.getLon());
                double vitesseEffective = deltaKm / (dtSeconds / 3600.0);
                double declaree = t.getVitesse() != null ? t.getVitesse() : 0.0;

                if ((declaree > 180.0 || Math.abs(vitesseEffective - declaree) > 40.0) && vitesseEffective < 160) {
                    t.setVitesse(vitesseEffective);
                    corrected = true;
                }
            }
        }
        // 3. fuelConsumed négatif -> 0
        if (t.getFuelConsumed() != null && t.getFuelConsumed() < 0) {
            t.setFuelConsumed(0.0);
            corrected = true;
        }

        // 4. rpm aberrant -> interpolation voisins
        if (t.getRpm() != null && (t.getRpm() < 0 || t.getRpm() > 6500)) { // 6500 est plus réaliste pour une flotte
            Double interp = interpolate(prev, next, Telemetry::getRpm);
            t.setRpm(interp != null ? interp : 750.0); // 750 RPM = Valeur par défaut d'un moteur allumé au ralenti
            corrected = true;
        }

        // 5. Capteur figé : etat=actif mais tout à 0 avec idle_time élevé
        if ("1".equals(t.getEtat()) && isZero(t.getVitesse()) && isZero(t.getRpm())
                && isZero(t.getFuelConsumed()) && t.getIdleTime() != null && t.getIdleTime() > 300) {

            Double rpmInterp = interpolate(prev, next, Telemetry::getRpm);
            Double fuelInterp = interpolate(prev, next, Telemetry::getFuelConsumed);

            // Correction logique : Si le moteur tourne à l'arrêt, le RPM doit être au ralenti (~750)
            t.setRpm(rpmInterp != null && rpmInterp > 0 ? rpmInterp : 750.0);

            if (fuelInterp != null && fuelInterp > 0) {
                t.setFuelConsumed(fuelInterp);
            }
            corrected = true;
        }

        // 6. Kilométrage négatif ou incohérent -> reprendre valeur précédente
        double toleranceMetres = 5.0;
        if (t.getKilometrage() != null && prev != null
                && (t.getKilometrage() < 0 || t.getKilometrage() < prev.getKilometrage() - toleranceMetres)) {
            t.setKilometrage(prev.getKilometrage());
            corrected = true;
        }

        return corrected;
    }


    private void applyFallbackCorrection(Telemetry t, Telemetry prev, Telemetry next) {
        Double rpmInterp = interpolate(prev, next, Telemetry::getRpm);
        if (rpmInterp != null) t.setRpm(rpmInterp);

        // On n'interpole la vitesse que si le régime moteur indique que le véhicule n'est pas éteint
        if (t.getRpm() != null && t.getRpm() > 500) {
            Double vInterp = interpolate(prev, next, Telemetry::getVitesse);
            if (vInterp != null) t.setVitesse(vInterp);
        }
    }
    private boolean isInvalidGps(Telemetry t) {
        if (t.getLat() == null || t.getLon() == null) return true;
        return t.getLat() < -90 || t.getLat() > 90
                || t.getLon() < -180 || t.getLon() > 180
                || (t.getLat() == 0 && t.getLon() == 0);
    }

    private boolean isZero(Double value) {
        return value != null && value == 0.0;
    }

    private Double interpolate(Telemetry prev, Telemetry next,
                               java.util.function.Function<Telemetry, Double> getter) {
        Double prevVal = prev != null ? getter.apply(prev) : null;
        Double nextVal = next != null ? getter.apply(next) : null;

        if (prevVal != null && nextVal != null) return (prevVal + nextVal) / 2.0;
        if (prevVal != null) return prevVal;
        if (nextVal != null) return nextVal;
        return null;
    }
}