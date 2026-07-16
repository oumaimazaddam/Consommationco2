package org.example.consommationco2.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripDetail {
    private String localisationDepart;
    private String localisationArrivee;
    private double dureeMinutes;
    private LocalDateTime heureDepart;
    private LocalDateTime heureArrivee;
    private double distanceKm;
    private double vitesseMoyenneKmh;
}