package com.stockflow.ai;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.config.AiProperties;

public final class OllamaClient implements AiClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final AiProperties properties;

    public OllamaClient(RestClient restClient, ObjectMapper objectMapper, AiProperties properties) {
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
            Map<String, Object> options = new LinkedHashMap<>();
            options.put("temperature", 0.2);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", properties.effectiveModel());
            body.put("system", systemPrompt);
            body.put("prompt", userPrompt);
            body.put("stream", false);
            body.put("options", options);

            String raw = restClient.post()
                    .uri(properties.effectiveBaseUrl() + "/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(objectMapper.writeValueAsString(body))
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(raw);
            String content = root.path("response").asText("");
            if (content.isBlank()) {
                throw new AiUnavailableException("O Ollama retornou uma resposta vazia.");
            }
            return content;
        } catch (AiUnavailableException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AiUnavailableException("Não foi possível consultar o Ollama local.", exception);
        }
    }
}
