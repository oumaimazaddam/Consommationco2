package org.example.consommationco2.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.consommationco2.model.AiRecommendationCache;
import org.example.consommationco2.model.VehicleCo2Result;
import org.example.consommationco2.repository.AiRecommendationCacheRepository;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AiRecommendationService {

    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";
    private static final double SEUIL_CHANGEMENT_PERCENT = 0.05; // 5% de tolérance avant régénération

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();
    private final AiRecommendationCacheRepository cacheRepository;

    public AiRecommendationService(AiRecommendationCacheRepository cacheRepository) {
        this.cacheRepository = cacheRepository;
    }

    public String genererRecommandation(VehicleCo2Result vehicule) {
        Optional<AiRecommendationCache> cacheExistant = cacheRepository.findByIdVehicule(vehicule.getIdVehicule());

        if (cacheExistant.isPresent()) {
            AiRecommendationCache cache = cacheExistant.get();
            double ancienCo2 = cache.getCo2KgAuMomentDuCalcul();
            double nouveauCo2 = vehicule.getCo2Kg();

            boolean donneesInchangees = ancienCo2 > 0
                    && Math.abs(nouveauCo2 - ancienCo2) / ancienCo2 < SEUIL_CHANGEMENT_PERCENT;

            if (donneesInchangees) {
                System.out.println("Recommandation IA récupérée du cache pour véhicule " + vehicule.getIdVehicule());
                return cache.getRecommandation();
            }
        }

        String recommandation = appellerOllama(vehicule);

        AiRecommendationCache nouveauCache = AiRecommendationCache.builder()
                .idVehicule(vehicule.getIdVehicule())
                .recommandation(recommandation)
                .co2KgAuMomentDuCalcul(vehicule.getCo2Kg())
                .genereLe(LocalDateTime.now())
                .build();

        cacheExistant.ifPresent(c -> nouveauCache.setId(c.getId()));
        cacheRepository.save(nouveauCache);

        return recommandation;
    }

    private String appellerOllama(VehicleCo2Result vehicule) {
        String prompt = construirePrompt(vehicule);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = Map.of(
                "model", "mistral:7b",
                "prompt", prompt,
                "stream", false
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(OLLAMA_URL, request, String.class);
            JsonNode root = mapper.readTree(response.getBody());
            return root.path("response").asText();

        } catch (Exception e) {
            System.err.println("Erreur appel Ollama : " + e.getMessage());
            return genererRecommandationRepli(vehicule);
        }
    }

    private String construirePrompt(VehicleCo2Result v) {
        return String.format("""
            Tu es un expert en gestion de flotte automobile et en réduction d'empreinte carbone.
            Voici les données d'un véhicule de flotte en Tunisie :

            - ID véhicule : %s
            - Distance parcourue : %.2f km
            - CO2 émis : %.2f kg
            - Type de carburant : %s
            - Vitesse moyenne : %.1f km/h
            - Segments de données ignorés (anomalies) : %d sur %d

            Rédige une explication courte (3-4 phrases) sur pourquoi ce véhicule a ce niveau d'émission,
            puis donne exactement 2 recommandations concrètes et actionnables pour réduire ses émissions.
            Réponds uniquement en français, sans introduction ni conclusion, format texte simple.
            """,
                v.getIdVehicule(), v.getDistanceKm(), v.getCo2Kg(), v.getTypeCarburant(),
                v.getVitesseMoyenneKmh(), v.getSegmentsIgnores(), v.getNombreSegments());
    }

    private String genererRecommandationRepli(VehicleCo2Result v) {
        return String.format(
                "Ce véhicule a parcouru %.1f km, émettant %.2f kg de CO2, cohérent avec un facteur "
                        + "d'émission %s standard. Recommandations : "
                        + "1) Surveiller les phases de ralenti prolongé "
                        + "pour réduire la surconsommation. "
                        + "2) Envisager une maintenance préventive si le taux "
                        + "d'anomalies GPS reste élevé.",
                v.getDistanceKm(), v.getCo2Kg(), v.getTypeCarburant()
        );
    }
}