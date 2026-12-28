package com.example.prototypeapp.service;

import com.example.prototypeapp.api.ChatResponse;
import com.example.prototypeapp.exception.ChatbotServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Service
public class ChatbotService {

    private static final int MAX_PROMPT_LENGTH = 4000;
    private static final String SYSTEM_INSTRUCTION =
            "You are a helpful, professional, and friendly assistant. "
                    + "Keep your answers concise and informative. Use markdown for formatting.";

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    @Autowired
    public ChatbotService(
            RestClient.Builder restClientBuilder,
            @Value("${ai.gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
            @Value("${ai.gemini.model:gemini-2.5-flash}") String model,
            @Value("${ai.service.key:}") String apiKey) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.model = model;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public ChatResponse getChatResponse(String userMessage) {
        if (userMessage == null || userMessage.trim().isEmpty()) {
            throw new ChatbotServiceException("Prompt cannot be empty.");
        }

        String trimmed = userMessage.trim();
        if (trimmed.length() > MAX_PROMPT_LENGTH) {
            throw new ChatbotServiceException("Prompt must be at most " + MAX_PROMPT_LENGTH + " characters.");
        }

        ChatResponse response = new ChatResponse();

        if (apiKey.isEmpty()) {
            response.setBotMessage(
                    "**Demo mode** (no `AI_SERVICE_API_KEY` configured): Received `" + trimmed + "`."
            );
            return response;
        }

        String reply = callGeminiApi(trimmed);
        response.setBotMessage(reply);
        return response;
    }

    @SuppressWarnings("unchecked")
    private String callGeminiApi(String prompt) {
        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of(
                        "parts", List.of(Map.of("text", SYSTEM_INSTRUCTION))
                ),
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", prompt))
                        )
                )
        );

        try {
            Map<String, Object> body = restClient.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("x-goog-api-key", apiKey)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            String text = extractCandidateText(body);
            if (text == null || text.isBlank()) {
                throw new ChatbotServiceException("Gemini API returned an empty response.");
            }
            return text;
        } catch (ChatbotServiceException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new ChatbotServiceException("Failed to communicate with Gemini AI service.", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private String extractCandidateText(Map<String, Object> body) {
        if (body == null) {
            return null;
        }
        Object candidatesObj = body.get("candidates");
        if (!(candidatesObj instanceof List<?> candidates) || candidates.isEmpty()) {
            return null;
        }
        Object firstCandidate = candidates.get(0);
        if (!(firstCandidate instanceof Map<?, ?> candidateMap)) {
            return null;
        }
        Object contentObj = candidateMap.get("content");
        if (!(contentObj instanceof Map<?, ?> contentMap)) {
            return null;
        }
        Object partsObj = contentMap.get("parts");
        if (!(partsObj instanceof List<?> parts) || parts.isEmpty()) {
            return null;
        }
        Object firstPart = parts.get(0);
        if (!(firstPart instanceof Map<?, ?> partMap)) {
            return null;
        }
        Object textObj = partMap.get("text");
        return textObj instanceof String text ? text : null;
    }
}
