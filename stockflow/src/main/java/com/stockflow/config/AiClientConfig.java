package com.stockflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.ai.AiClient;
import com.stockflow.ai.NoopAiClient;
import com.stockflow.ai.OllamaClient;
import com.stockflow.ai.OpenAiCompatibleClient;

@Configuration
public class AiClientConfig {

    @Bean
    @SuppressWarnings("deprecation")
    public AiClient aiClient(AiProperties properties, RestClient.Builder builder, ObjectMapper objectMapper) {
        if (!properties.useAi()) {
            return new NoopAiClient();
        }

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) properties.timeout().toMillis());
        factory.setReadTimeout((int) properties.timeout().toMillis());
        RestClient restClient = builder.requestFactory(factory).build();

        return "openai".equals(properties.effectiveProvider())
                ? new OpenAiCompatibleClient(restClient, objectMapper, properties)
                : new OllamaClient(restClient, objectMapper, properties);
    }
}
