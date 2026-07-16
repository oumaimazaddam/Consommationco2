package org.example.consommationco2.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "vehicle_usage_result")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class VehicleUsageResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_vehicule", nullable = false)
    private String idVehicule;

    private double tempsConduiteMinutes;
    private double tempsArretMinutes;

    @Column(name = "top_localisation")
    private String topLocalisation; // localisation la plus visitée (résumé simple)

    @Column(name = "top_localisation_visites")
    private int topLocalisationVisites;

    @Column(name = "calcule_le")
    private LocalDateTime calculeLe;
}