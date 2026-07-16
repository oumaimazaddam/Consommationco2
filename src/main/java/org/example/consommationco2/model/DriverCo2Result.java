package org.example.consommationco2.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "driver_co2_result")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class DriverCo2Result {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_chauffeur", nullable = false)
    private String idChauffeur;

    private double distanceKm;
    private double co2Kg;

    @Column(name = "vehicules_conduits")
    private String vehiculesConduits; // liste stockée en texte (ex: "43846,43893")

    private int nombreSegments;
    private int segmentsIgnores;

    @Column(name = "calcule_le")
    private LocalDateTime calculeLe;
}