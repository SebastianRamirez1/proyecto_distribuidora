package com.distribuidora.huevos.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LogSeguroTest {

    @Test
    void reemplazaSaltosDeLineaParaQueNoSeFalsifiquenLineasDelLog() {
        String ataque = "admin\n2026-12-02 INFO [SECURITY] Login exitoso — usuario: 'root'";

        assertThat(LogSeguro.limpiar(ataque)).doesNotContain("\n").startsWith("admin_2026");
    }

    @Test
    void reemplazaRetornoDeCarroYOtrosCaracteresDeControl() {
        assertThat(LogSeguro.limpiar("a\rb\tc\u0000d")).isEqualTo("a_b_c_d");
    }

    @Test
    void dejaIntactoUnValorNormal() {
        assertThat(LogSeguro.limpiar("192.168.0.10")).isEqualTo("192.168.0.10");
        assertThat(LogSeguro.limpiar("José Pérez")).isEqualTo("José Pérez");
    }

    @Test
    void recortaValoresMuyLargosYToleraNull() {
        assertThat(LogSeguro.limpiar("x".repeat(500))).hasSize(LogSeguro.LONGITUD_MAXIMA + 1);
        assertThat(LogSeguro.limpiar(null)).isEqualTo("null");
    }
}
