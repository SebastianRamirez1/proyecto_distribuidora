package com.distribuidora.huevos.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecretoLocalTest {

    @Test
    void usaElValorConfiguradoCuandoExiste() {
        MockEnvironment env = new MockEnvironment();

        String valor = SecretoLocal.resolver("mi-secreto", "JWT_SECRET", 64, env, false);

        assertThat(valor).isEqualTo("mi-secreto");
    }

    @Test
    void generaUnValorAleatorioEnDesarrolloCuandoFalta() {
        MockEnvironment env = new MockEnvironment();

        String a = SecretoLocal.resolver("", "JWT_SECRET", 64, env, false);
        String b = SecretoLocal.resolver(null, "JWT_SECRET", 64, env, false);

        assertThat(a).hasSize(128).matches("[0-9a-f]+");
        assertThat(b).hasSize(128).isNotEqualTo(a);
    }

    @Test
    void fallaEnProdCuandoFalta() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");

        assertThatThrownBy(() -> SecretoLocal.resolver("  ", "JWT_SECRET", 64, env, false))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void jwtUtilFuncionaConSecretoGenerado() {
        JwtUtil jwt = new JwtUtil("", 60_000, new MockEnvironment());

        String token = jwt.generarToken("admin");

        assertThat(jwt.esValido(token)).isTrue();
        assertThat(jwt.extraerUsername(token)).isEqualTo("admin");
    }

    @Test
    void tokenFirmadoConOtroSecretoEsRechazado() {
        JwtUtil emisor   = new JwtUtil("", 60_000, new MockEnvironment());
        JwtUtil receptor = new JwtUtil("", 60_000, new MockEnvironment());

        assertThat(receptor.esValido(emisor.generarToken("admin"))).isFalse();
    }
}
