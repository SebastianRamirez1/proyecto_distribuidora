package com.distribuidora.huevos.infrastructure.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * El límite de intentos de login no se puede saltar inventando la cabecera X-Forwarded-For: la IP la
 * resuelve Tomcat, que solo cree esa cabecera cuando viene del proxy de la red interna.
 */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
@DirtiesContext
class LoginRateLimitApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void cambiarXForwardedForNoReiniciaLosIntentos() throws Exception {
        for (int i = 0; i < LoginRateLimiter.MAX_INTENTOS; i++) {
            mvc.perform(post("/api/auth/login")
                            .header("X-Forwarded-For", "10.0.0." + i)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"admin\",\"password\":\"mala\"}"))
                    .andExpect(status().isUnauthorized());
        }

        mvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", "203.0.113.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"clave-de-prueba\"}"))
                .andExpect(status().isTooManyRequests());
    }
}
