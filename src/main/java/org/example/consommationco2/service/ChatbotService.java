package org.example.consommationco2.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.consommationco2.model.ChatMessageDto;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ChatbotService {

    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";
    private static final int TOP_K = 5;

    // Ne matche un identifiant que s'il est précédé du mot "véhicule" (évite de confondre avec CO2/distance)
    private static final Pattern PATTERN_ID_VEHICULE = Pattern.compile("véhicule\\s+(\\d{3,6})", Pattern.CASE_INSENSITIVE);

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper mapper = new ObjectMapper();
    private final EmbeddingService embeddingService;
    private final JdbcTemplate jdbcTemplate;

    public ChatbotService(EmbeddingService embeddingService, JdbcTemplate jdbcTemplate) {
        this.embeddingService = embeddingService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public String repondre(String question, List<ChatMessageDto> historique) {
        // 1. Enrichit la question avec le contexte conversationnel (résout "ce véhicule" -> "véhicule 43846")
        String questionEnrichie = enrichirQuestionAvecHistorique(question, historique);

        // 2. Cherche un ID explicite dans la question ENRICHIE
        String idExtrait = extraireIdentifiant(questionEnrichie);

        List<String> documentsPertinents;

        if (idExtrait != null) {
            // Recherche EXACTE prioritaire : garantit qu'on récupère les bons documents
            documentsPertinents = jdbcTemplate.query(
                    "SELECT contenu FROM vehicle_document WHERE id_vehicule = ? LIMIT 10",
                    (rs, rowNum) -> rs.getString("contenu"),
                    idExtrait
            );

            // Filet de sécurité si aucun document exact trouvé
            if (documentsPertinents.isEmpty()) {
                documentsPertinents = rechercheVectorielle(questionEnrichie);
            }
        } else {
            documentsPertinents = rechercheVectorielle(questionEnrichie);
        }

        String contexteDocuments = String.join("\n", documentsPertinents);
        String prompt = construirePrompt(question, contexteDocuments, historique);
        return appellerOllama(prompt);
    }

    private List<String> rechercheVectorielle(String question) {
        float[] questionEmbedding = embeddingService.genererEmbedding(question);
        String vectorLitteral = vectorToPgLiteral(questionEmbedding);

        return jdbcTemplate.query(
                "SELECT contenu FROM vehicle_document ORDER BY embedding <=> ?::vector LIMIT ?",
                (rs, rowNum) -> rs.getString("contenu"),
                vectorLitteral, TOP_K
        );
    }

    /**
     * Si la question ne contient pas déjà un ID, cherche le dernier véhicule
     * mentionné dans l'historique et l'injecte explicitement.
     */
    private String enrichirQuestionAvecHistorique(String question, List<ChatMessageDto> historique) {
        if (extraireIdentifiant(question) != null) {
            return question; // déjà explicite, rien à faire
        }

        if (historique == null || historique.isEmpty()) return question;

        String dernierId = extraireDernierIdentifiant(historique);

        if (dernierId != null) {
            return "Concernant le véhicule " + dernierId + " : " + question;
        }

        return question;
    }

    private String extraireIdentifiant(String texte) {
        Matcher matcher = PATTERN_ID_VEHICULE.matcher(texte);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String extraireDernierIdentifiant(List<ChatMessageDto> historique) {
        for (int i = historique.size() - 1; i >= 0; i--) {
            String id = extraireIdentifiant(historique.get(i).getTexte());
            if (id != null) return id;
        }
        return null;
    }

    private String appellerOllama(String prompt) {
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
            return "Désolé, je ne peux pas répondre pour le moment.";
        }
    }

    private String construirePrompt(String question, String contexteDocuments, List<ChatMessageDto> historique) {
        String historiqueTexte = (historique == null || historique.isEmpty())
                ? "Aucun échange précédent."
                : historique.stream()
                .map(m -> ("user".equals(m.getRole()) ? "Utilisateur: " : "Assistant: ") + m.getTexte())
                .collect(Collectors.joining("\n"));

        return String.format("""
                Tu es un assistant spécialisé dans l'analyse d'une flotte de véhicules.
                Réponds à la question en tenant compte de l'historique de conversation pour résoudre
                les références comme "ce véhicule", "il", "celui-ci".
                Base-toi UNIQUEMENT sur les informations fournies ci-dessous.
                Si l'information n'y figure pas, dis-le clairement plutôt que d'inventer.
                Ne mélange JAMAIS les données de véhicules différents : utilise exactement
                l'identifiant et les chiffres tels qu'ils apparaissent ci-dessous, sans les modifier.
                Réponds en français, de façon concise (2-4 phrases).

                HISTORIQUE DE LA CONVERSATION :
                %s

                INFORMATIONS PERTINENTES (base de données) :
                %s

                NOUVELLE QUESTION : %s

                RÉPONSE :
                """, historiqueTexte, contexteDocuments, question);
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