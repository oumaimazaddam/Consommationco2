package org.example.consommationco2.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "telemetry", indexes = {
        @Index(name = "idx_vehicule_date", columnList = "idVehicule, dateReception")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Telemetry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_original")
    private String idOriginal;

    @Column(name = "date_reception", nullable = false)
    private LocalDateTime dateReception;

    @Column(name = "id_vehicule", nullable = false)
    private String idVehicle;
    @Transient
    @Builder.Default
    private boolean statisticalAnomaly = false;

    @Transient
    @Builder.Default
    private double anomalyScore = 0.0;
    private String idCourse;
    private String idChauffeur;
    @Column(name = "localisation")
    private String localisation;
    private Double lat;
    private Double lon;
    private Double vitesse;
    private Double direz;
    private Double heading;

    private Double kilometrage;
    private String etat;

    @Column(name = "idle_time")
    private Double idleTime;

    private Double fuel;

    @Column(name = "fuel_consumed")
    private Double fuelConsumed;

    private Double rpm;

    @Column(name = "max_speed")
    private Double maxSpeed;

    private String type;

    @Column(name = "pedal_position")
    private Double pedalPosition;

    @Column(name = "eco_driving")
    private String ecoDriving;
}