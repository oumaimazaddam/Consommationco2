package org.example.consommationco2.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "daily_co2_result")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class DailyCo2Result {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_vehicule", nullable = false)
    private String idVehicule;

    @Column(name = "jour", nullable = false)
    private LocalDate jour;
    @Column(name = "id_chauffeur")
    private String idChauffeur;  // NOUVEAU
    private double distanceKm;
    private double co2Kg;
}