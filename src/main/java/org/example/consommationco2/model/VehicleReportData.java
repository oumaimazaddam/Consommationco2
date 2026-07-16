package org.example.consommationco2.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class VehicleReportData {
    private String idVehicule;
    private double distanceKm;
    private double co2Kg;
    private String typeCarburant;
    private double vitesseMoyenneKmh;
    private int nombreSegments;
    private int segmentsIgnores;
    private String recommandationIA;
    private String cheminImageTrajet; // chemin temporaire vers le PNG du trajet
}