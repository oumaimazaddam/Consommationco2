package org.example.consommationco2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.consommationco2.model.ChatMessageDto;
import org.example.consommationco2.service.ChatbotService;
import org.example.consommationco2.service.ImageAnalysisService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chatbot")
@CrossOrigin(origins = "http://localhost:4200")
public class ChatbotController {

    private final ChatbotService chatbotService;
    private final ImageAnalysisService imageAnalysisService;
    private final ObjectMapper mapper = new ObjectMapper();

    public ChatbotController(ChatbotService chatbotService, ImageAnalysisService imageAnalysisService) {
        this.chatbotService = chatbotService;
        this.imageAnalysisService = imageAnalysisService;
    }

    @PostMapping("/ask")
    public Map<String, String> demander(@RequestBody ChatRequest request) {
        String reponse = chatbotService.repondre(request.getQuestion(), request.getHistorique());
        return Map.of("reponse", reponse);
    }

    /**
     * Nouvel endpoint : question accompagnée d'une image (multipart).
     */
    @PostMapping(value = "/ask-with-image", consumes = "multipart/form-data")
    public Map<String, String> demanderAvecImage(
            @RequestParam("question") String question,
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "historique", required = false) String historiqueJson) throws Exception {

        // 1. Analyse l'image pour extraire un éventuel identifiant véhicule
        String idExtrait = imageAnalysisService.analyserImage(image);

        // 2. Construit une question enrichie avec l'info extraite de l'image
        String questionEnrichie = "AUCUN".equalsIgnoreCase(idExtrait)
                ? question + " (Aucun identifiant trouvé sur l'image fournie)"
                : "Concernant le véhicule " + idExtrait + " : " + question;

        List<ChatMessageDto> historique = historiqueJson != null
                ? List.of(mapper.readValue(historiqueJson, ChatMessageDto[].class))
                : List.of();

        String reponse = chatbotService.repondre(questionEnrichie, historique);
        return Map.of("reponse", reponse, "idDetecte", idExtrait);
    }

    public static class ChatRequest {
        private String question;
        private List<ChatMessageDto> historique;

        public String getQuestion() { return question; }
        public void setQuestion(String question) { this.question = question; }
        public List<ChatMessageDto> getHistorique() { return historique; }
        public void setHistorique(List<ChatMessageDto> historique) { this.historique = historique; }
    }
}