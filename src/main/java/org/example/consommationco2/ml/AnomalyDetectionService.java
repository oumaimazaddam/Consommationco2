package org.example.consommationco2.ml;

import org.example.consommationco2.model.Telemetry;
import smile.anomaly.IsolationForest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AnomalyDetectionService {

    /**
     * Entraîne Isolation Forest et MARQUE directement les objets Telemetry
     * (statisticalAnomaly + anomalyScore), au lieu de retourner une liste séparée.
     * Ainsi, un seul dataset circule dans tout le pipeline.
     */
    public void markAnomalies(List<Telemetry> data, double contaminationRate) {
        List<Telemetry> usableData = new ArrayList<>();
        for (Telemetry t : data) {
            if (t.getVitesse() != null && t.getRpm() != null) {
                usableData.add(t);
            }
        }

        if (usableData.isEmpty()) {
            System.out.println("Aucune donnée exploitable pour Isolation Forest.");
            return;
        }

        double[][] features = new double[usableData.size()][];
        for (int i = 0; i < usableData.size(); i++) {
            Telemetry t = usableData.get(i);
            features[i] = new double[]{
                    t.getVitesse(),
                    t.getRpm(),
                    t.getFuel() != null ? t.getFuel() : 0.0,
                    t.getIdleTime() != null ? t.getIdleTime() : 0.0,
                    t.getPedalPosition() != null ? t.getPedalPosition() : 0.0
            };
        }

        System.out.println("Entraînement Isolation Forest sur " + features.length + " lignes...");
        IsolationForest model = IsolationForest.fit(features);

        double[] scores = new double[features.length];
        for (int i = 0; i < features.length; i++) {
            scores[i] = model.score(features[i]);
        }

        double[] sortedScores = scores.clone();
        java.util.Arrays.sort(sortedScores);
        int thresholdIndex = (int) (sortedScores.length * (1 - contaminationRate));
        double threshold = sortedScores[Math.min(thresholdIndex, sortedScores.length - 1)];

        int flagged = 0;
        for (int i = 0; i < features.length; i++) {
            Telemetry t = usableData.get(i);
            t.setAnomalyScore(scores[i]);
            if (scores[i] >= threshold) {
                t.setStatisticalAnomaly(true);
                flagged++;
            }
        }

        System.out.println("Anomalies marquées : " + flagged + " / " + usableData.size()
                + " (" + String.format("%.2f", 100.0 * flagged / usableData.size()) + "%)");
    }
}