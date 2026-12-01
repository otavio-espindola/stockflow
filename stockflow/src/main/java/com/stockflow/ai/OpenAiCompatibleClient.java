package com.stockflow.ai;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.config.AiProperties;

public final class OpenAiCompatibleClient implements AiClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final AiProperties properties;

    public OpenAiCompatibleClient(RestClient restClient, ObjectMapper objectMapper, AiProperties properties) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        try {
            Map<String, Object> systemMessage = new LinkedHashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", systemPrompt);

            Map<String, Object> userMessage = new LinkedHashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", userPrompt);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", properties.effectiveModel());
            body.put("temperature", 0.2);
            body.put("messages", List.of(systemMessage, userMessage));

            String raw = restClient.post()
                    .uri(properties.effectiveBaseUrl() + "/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(objectMapper.writeValueAsString(body))
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                throw new AiUnavailableException("O provedor de IA retornou uma resposta vazia.");
            }
            return content;
        } catch (AiUnavailableException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AiUnavailableException("Não foi possível consultar o provedor de IA.", exception);
        }
    }
}
