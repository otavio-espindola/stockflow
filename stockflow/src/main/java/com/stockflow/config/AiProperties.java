package com.stockflow.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.ai")
public record AiProperties(
        boolean enabled,
        String provider,
        String baseUrl,
        String model,
        String apiKey,
        Duration timeout) {

    public String effectiveProvider() {
        if (!enabled) {
            return "off";
        }
        String value = provider == null || provider.isBlank() ? "auto" : provider.trim().toLowerCase();
        if ("auto".equals(value)) {
            return apiKey != null && !apiKey.isBlank() ? "openai" : "ollama";
        }
        return value;
    }

    public String effectiveBaseUrl() {
        if (baseUrl != null && !baseUrl.isBlank()) {
            return baseUrl.replaceAll("/+$", "");
        }
        return "openai".equals(effectiveProvider())
                ? "https://api.openai.com/v1"
                : "http://localhost:11434";
    }

    public String effectiveModel() {
        if (model != null && !model.isBlank()) {
            return model;
        }
        return "openai".equals(effectiveProvider()) ? "gpt-4o-mini" : "llama3.2";
    }

    public boolean useAi() {
        return enabled && !"off".equals(effectiveProvider());
    }
}
