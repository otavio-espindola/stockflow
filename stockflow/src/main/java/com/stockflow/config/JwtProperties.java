package com.stockflow.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.jwt")
public record JwtProperties(String secret, long expirationMinutes) {

    private static final Logger log = LoggerFactory.getLogger(JwtProperties.class);
    private static final String DEV_SECRET = "stockflow-dev-secret-key-with-at-least-32-characters-long";

    public JwtProperties {
        if (secret == null || secret.isBlank()) {
            secret = DEV_SECRET;
        } else if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            log.warn("STOCKFLOW_JWT_SECRET tem menos de 32 bytes. Usando chave derivada apenas para desenvolvimento; "
                    + "defina um segredo forte antes de expor a aplicação.");
            secret = derivedSecret(secret);
        }
        if (expirationMinutes <= 0) {
            throw new IllegalArgumentException("stockflow.jwt.expiration-minutes deve ser maior que zero");
        }
    }

    private static String derivedSecret(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Algoritmo SHA-256 não disponível.", exception);
        }
    }
}
