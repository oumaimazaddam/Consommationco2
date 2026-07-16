package org.example.consommationco2.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "vehicle_co2_result")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class VehicleCo2Result {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_vehicule", nullable = false)
    private String idVehicule;

    private double distanceKm;
    private double co2Kg;
    private String typeCarburant;
    private double vitesseMoyenneKmh;
    private double vitesseMaxKmh;
    private int nombreSegments;
    private int segmentsIgnores;

    @Column(name = "calcule_le")
    private LocalDateTime calculeLe;
}