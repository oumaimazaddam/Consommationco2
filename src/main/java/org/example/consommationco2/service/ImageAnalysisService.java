package org.example.consommationco2.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class ImageAnalysisService {

    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Envoie l'image à un modèle de vision et demande d'extraire
     * tout identifiant/numéro visible sur l'image.
     */
    public String analyserImage(MultipartFile image) throws Exception {
        String imageBase64 = Base64.getEncoder().encodeToString(image.getBytes());

        String prompt = "Regarde cette image attentivement. S'il y a un numéro, "
                + "un identifiant de véhicule, une plaque d'immatriculation ou tout texte "
                + "numérique visible, extrais-le exactement. Réponds uniquement avec le "
                + "numéro trouvé, ou 'AUCUN' si tu n'en vois pas.";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = Map.of(
                "model", "minicpm-v",
                "prompt", prompt,
                "images", List.of(imageBase64),
                "stream", false
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(OLLAMA_URL, request, String.class);
            JsonNode root = mapper.readTree(response.getBody());
            return root.path("response").asText().trim();
        } catch (Exception e) {
            return "AUCUN";
        }
    }
}