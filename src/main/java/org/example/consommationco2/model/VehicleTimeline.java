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
public class VehicleTimeline {
    private String idVehicule;
    private double tempsConduiteMinutes;
    private double tempsArretMinutes;
    private List<ActivityPeriod> periodes; // timeline chronologique complète
}