package org.example.consommationco2.service;

import org.example.consommationco2.model.*;
import org.example.consommationco2.repository.DriverCo2ResultRepository;
import org.example.consommationco2.repository.VehicleCo2ResultRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentIndexingService {

    private final VehicleCo2ResultRepository co2Repository;
    private final DriverCo2ResultRepository driverRepository;
    private final EmbeddingService embeddingService;
    private final JdbcTemplate jdbcTemplate;
    private final VehicleUsageAnalysisService usageAnalysisService;

    public DocumentIndexingService(VehicleCo2ResultRepository co2Repository,
                                   DriverCo2ResultRepository driverRepository,
                                   EmbeddingService embeddingService,
                                   JdbcTemplate jdbcTemplate,
                                   VehicleUsageAnalysisService usageAnalysisService) {
        this.co2Repository = co2Repository;
        this.driverRepository = driverRepository;
        this.embeddingService = embeddingService;
        this.jdbcTemplate = jdbcTemplate;
        this.usageAnalysisService = usageAnalysisService;
    }

    /**
     * Reconstruit l'index vectoriel à partir des données actuelles.
     * cleanData est nécessaire pour recalculer les trajets détaillés.
     */
    public void reindexerTout(List<Telemetry> cleanData) {
        jdbcTemplate.update("DELETE FROM vehicle_document");

        int nbVehicules = indexerVehicules();
        int nbChauffeurs = indexerChauffeurs();
        int nbAnomalies = indexerAnomalies();
        int nbTrajets = indexerTrajets(cleanData);

        int total = nbVehicules + nbChauffeurs + nbAnomalies + nbTrajets;
        System.out.println("Réindexation RAG terminée : " + total + " documents "
                + "(" + nbVehicules + " véhicules, " + nbChauffeurs + " chauffeurs, "
                + nbAnomalies + " anomalies, " + nbTrajets + " trajets).");
    }

    private int indexerVehicules() {
        List<VehicleCo2Result> vehicules = co2Repository.findAll();
        for (VehicleCo2Result v : vehicules) {
            String contenu = String.format(
                    "Véhicule %s : distance parcourue %.2f km, CO2 émis %.2f kg, "
                            + "carburant %s, vitesse moyenne %.1f km/h, vitesse maximale %.1f km/h.",
                    v.getIdVehicule(), v.getDistanceKm(), v.getCo2Kg(),
                    v.getTypeCarburant(), v.getVitesseMoyenneKmh(), v.getVitesseMaxKmh());

            indexerDocument(v.getIdVehicule(), contenu);
        }
        return vehicules.size();
    }

    private int indexerChauffeurs() {
        List<DriverCo2Result> chauffeurs = driverRepository.findAll();
        for (DriverCo2Result d : chauffeurs) {
            String contenu = String.format(
                    "Chauffeur %s : distance parcourue %.2f km, CO2 émis %.2f kg, "
                            + "véhicules conduits : %s.",
                    d.getIdChauffeur(), d.getDistanceKm(), d.getCo2Kg(), d.getVehiculesConduits());

            indexerDocument(d.getIdChauffeur(), contenu);
        }
        return chauffeurs.size();
    }

    /**
     * Document par véhicule sur la qualité de ses données (anomalies/corrections).
     */
    private int indexerAnomalies() {
        List<VehicleCo2Result> vehicules = co2Repository.findAll();
        int compteur = 0;

        for (VehicleCo2Result v : vehicules) {
            int totalSegments = v.getNombreSegments() + v.getSegmentsIgnores();
            if (totalSegments == 0) continue;

            double tauxAnomalies = 100.0 * v.getSegmentsIgnores() / totalSegments;

            String niveauQualite = tauxAnomalies < 5 ? "bonne"
                    : tauxAnomalies < 15 ? "moyenne"
                      : "faible";

            String contenu = String.format(
                    "Qualité des données du véhicule %s : %d segments valides analysés, "
                            + "%d segments ignorés comme anomalies (%.1f%% du total). "
                            + "Qualité de données jugée %s. %s",
                    v.getIdVehicule(), v.getNombreSegments(), v.getSegmentsIgnores(), tauxAnomalies, niveauQualite,
                    tauxAnomalies > 15
                            ? "Ce véhicule pourrait avoir un capteur GPS instable ou défaillant, nécessitant une vérification."
                            : "Aucune action particulière requise sur les capteurs de ce véhicule."
            );

            indexerDocument(v.getIdVehicule(), contenu);
            compteur++;
        }
        return compteur;
    }

    /**
     * Un document par trajet significatif (vers chaque localisation fréquentée).
     */
    private int indexerTrajets(List<Telemetry> cleanData) {
        List<VehicleUsageProfile> profils = usageAnalysisService.analyzeAll(cleanData);
        int compteur = 0;

        for (VehicleUsageProfile profil : profils) {
            for (LocationVisit visite : profil.getTopLocalisations()) {
                for (TripDetail trajet : visite.getTrajets()) {
                    String contenu = String.format(
                            "Trajet du véhicule %s : depuis \"%s\" vers \"%s\", "
                                    + "distance %.2f km, durée %.1f minutes, vitesse moyenne %.1f km/h, "
                                    + "effectué le %s.",
                            profil.getIdVehicule(),
                            trajet.getLocalisationDepart(),
                            trajet.getLocalisationArrivee(),
                            trajet.getDistanceKm(),
                            trajet.getDureeMinutes(),
                            trajet.getVitesseMoyenneKmh(),
                            trajet.getHeureDepart());

                    indexerDocument(profil.getIdVehicule(), contenu);
                    compteur++;
                }
            }
        }
        return compteur;
    }

    private void indexerDocument(String idRef, String contenu) {
        float[] embedding = embeddingService.genererEmbedding(contenu);
        String vectorLitteral = vectorToPgLiteral(embedding);

        jdbcTemplate.update(
                "INSERT INTO vehicle_document (id_vehicule, contenu, embedding) VALUES (?, ?, ?::vector)",
                idRef, contenu, vectorLitteral
        );
    }

    private String vectorToPgLiteral(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            sb.append(vector[i]);
            if (i < vector.length - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }
}