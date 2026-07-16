package org.example.consommationco2.model;

import jakarta.persistence.*;
import lombok.*;
import com.pgvector.PGvector;

@Entity
@Table(name = "vehicle_document")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class VehicleDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_vehicule")
    private String idVehicule;

    @Column(name = "contenu", length = 2000)
    private String contenu; // texte descriptif du véhicule/chauffeur (le "document")

    @Column(name = "embedding", columnDefinition = "vector(768)") // 768 = dimension du modèle d'embedding
    private String embedding; // stocké via requête native, pas directement mappable en JPA standard
}