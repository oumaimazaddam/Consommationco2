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
public class ActivityPeriod {
    private String type;              // "CONDUITE" ou "ARRET"

    private LocalDateTime heureDebut;  // p1
    private LocalDateTime heureFin;    // p2
    private double dureeMinutes;       // p2 - p1

    private Double latDebut;
    private Double lonDebut;
    private String localisationDebut;

    private Double latFin;
    private Double lonFin;
    private String localisationFin;
}