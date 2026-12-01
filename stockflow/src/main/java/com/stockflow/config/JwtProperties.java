package com.stockflow.config;

import java.nio.charset.StandardCharsets;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.jwt")
public record JwtProperties(String secret, long expirationMinutes) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("stockflow.jwt.secret deve ter pelo menos 32 bytes");
        }
        if (expirationMinutes <= 0) {
            throw new IllegalArgumentException("stockflow.jwt.expiration-minutes deve ser maior que zero");
        }
    }
}
