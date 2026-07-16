package org.example.consommationco2.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
public class EmbeddingService {

    private static final String OLLAMA_EMBED_URL = "http://localhost:11434/api/embeddings";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();

    public float[] genererEmbedding(String texte) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = Map.of(
                "model", "nomic-embed-text",
                "prompt", texte
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(OLLAMA_EMBED_URL, request, String.class);

        try {
            JsonNode root = mapper.readTree(response.getBody());
            JsonNode embeddingNode = root.path("embedding");

            List<Float> valeurs = StreamSupport.stream(embeddingNode.spliterator(), false)
                    .map(JsonNode::floatValue)
                    .collect(Collectors.toList());

            float[] resultat = new float[valeurs.size()];
            for (int i = 0; i < valeurs.size(); i++) resultat[i] = valeurs.get(i);
            return resultat;

        } catch (Exception e) {
            throw new RuntimeException("Erreur génération embedding", e);
        }
    }
}