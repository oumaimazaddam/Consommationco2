package org.example.consommationco2.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_recommendation_cache")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class AiRecommendationCache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_vehicule", nullable = false, unique = true)
    private String idVehicule;

    @Column(name = "recommandation", length = 2000)
    private String recommandation;

    @Column(name = "co2_kg_au_moment_du_calcul")
    private double co2KgAuMomentDuCalcul; // pour détecter si les données ont changé

    @Column(name = "genere_le")
    private LocalDateTime genereLe;
}