package org.example.consommationco2.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleCo2Summary {
    private String idVehicule;
    private double distanceTotaleKm;
    private double co2TotalKg;
    private FuelType fuelType;
    private int nombreSegments;
    private int segmentsIgnores;
}
