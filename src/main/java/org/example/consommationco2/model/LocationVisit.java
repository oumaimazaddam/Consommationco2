package org.example.consommationco2.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LocationVisit {
    private String localisation;
    private int nombreVisites;
    private double tempsConduiteTotalMinutes;
    private double distanceTotaleKm;
    private double vitesseMoyenneKmh;
    private List<TripDetail> trajets;
}