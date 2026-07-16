package org.example.consommationco2.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleDistanceSummary {
    private String idVehicule;

    private double kilometrageDebut;   // première valeur connue (en km)
    private double kilometrageFin;     // dernière valeur connue (en km)
    private double distanceTotaleKm;   // somme des segments valides

    private double vitesseMoyenneKmh;  // distance / temps total de conduite
    private double vitesseMaxKmh;      // vitesse la plus élevée observée

    private int nombreSegments;        // segments utilisés dans le calcul
    private int segmentsIgnores;       // segments aberrants exclus
}