package org.example.consommationco2.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DriverCo2Summary {
    private String idChauffeur;
    private double distanceTotaleKm;
    private double co2TotalKg;
    private Set<String> vehiculesConduits;   // véhicules différents utilisés par ce chauffeur
    private int nombreSegments;
    private int segmentsIgnores;
}