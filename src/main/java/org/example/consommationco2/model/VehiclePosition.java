package org.example.consommationco2.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "vehicle_position", indexes = {
        @Index(name = "idx_position_vehicule", columnList = "idVehicule, dateReception")
})
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class VehiclePosition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_vehicule", nullable = false)
    private String idVehicule;

    private Double lat;
    private Double lon;
    private Double vitesse;

    @Column(name = "date_reception")
    private LocalDateTime dateReception;
}