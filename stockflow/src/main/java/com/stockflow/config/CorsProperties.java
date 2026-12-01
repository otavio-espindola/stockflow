package com.stockflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.cors")
public record CorsProperties(String allowedOrigins) {
}
