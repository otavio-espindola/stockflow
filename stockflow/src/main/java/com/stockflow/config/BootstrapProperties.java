package com.stockflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.bootstrap")
public record BootstrapProperties(String adminName, String adminEmail, String adminPassword) {
}
