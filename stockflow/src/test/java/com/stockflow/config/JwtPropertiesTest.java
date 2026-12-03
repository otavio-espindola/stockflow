package com.stockflow.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

    @Test
    void deveUsarSegredoPadraoQuandoAusente() {
        JwtProperties properties = new JwtProperties(null, 60);

        assertThat(properties.secret()).isNotBlank();
        assertThat(properties.secret().getBytes(StandardCharsets.UTF_8)).hasSizeGreaterThanOrEqualTo(32);
    }

    @Test
    void deveDerivarSegredoCurtoSemQuebrarInicializacao() {
        JwtProperties properties = new JwtProperties("curto", 60);

        assertThat(properties.secret()).isNotEqualTo("curto");
        assertThat(properties.secret().getBytes(StandardCharsets.UTF_8)).hasSizeGreaterThanOrEqualTo(32);
    }

    @Test
    void deveManterSegredoValidoInalterado() {
        String secret = "um-segredo-forte-com-mais-de-32-caracteres";

        assertThat(new JwtProperties(secret, 60).secret()).isEqualTo(secret);
    }
}
