package com.distribuidora.huevos.infrastructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** El diagnóstico de la hoja con el contexto real (base H2 propia: guarda bloques de la jornada). */
@SpringBootTest(
        properties = {
            "app.username=admin",
            "app.password=clave-de-prueba",
            "spring.datasource.url=jdbc:h2:mem:diagnostico_hoja_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
        })
@AutoConfigureMockMvc
class DiagnosticoHojaApiTest {

    private static final String INVENTARIO = "{\"lineas\":["
            + "{\"tipo\":\"EXTRA\",\"precioBase\":16500},{\"tipo\":\"AA\",\"precioBase\":15300},"
            + "{\"tipo\":\"A\",\"precioBase\":15000},{\"tipo\":\"B\",\"precioBase\":14500}],\"excepciones\":[]}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String token;

    @BeforeEach
    void login() throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"clave-de-prueba\"}"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        token = "Bearer " + json.readTree(body).get("token").asText();
    }

    private ResultActions enviar(MockHttpServletRequestBuilder req, String body) throws Exception {
        return mvc.perform(req.header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private JsonNode leer(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private JsonNode hoja(String fecha) throws Exception {
        return leer(mvc.perform(get("/api/hoja-liquidacion?fecha=" + fecha).header("Authorization", token))
                .andExpect(status().isOk()));
    }

    @Test
    void senalaElHuevoQueEntroSinDeudaConProveedores() throws Exception {
        String fecha = leer(mvc.perform(get("/api/jornadas/activa").header("Authorization", token)))
                .get("fecha")
                .asText();
        enviar(post("/api/inventario/cargar-bulk"), "{\"extra\":10,\"aa\":0,\"a\":0,\"b\":0}")
                .andExpect(status().isOk());
        enviar(put("/api/liquidacion/inventario?fecha=" + fecha), INVENTARIO).andExpect(status().isOk());

        JsonNode huevo = null;
        for (JsonNode h : hoja(fecha).get("diagnostico")) {
            if (h.get("tipo").asText().equals("HUEVO_SIN_DEUDA")) {
                huevo = h;
            }
        }
        assertThat(huevo).as("hallazgo de huevo sin deuda").isNotNull();
        assertThat(huevo.get("donde").asText()).isEqualTo("PROVEEDORES");
        assertThat(huevo.get("mensaje").asText()).contains("EXTRA");
        // Al menos las 10 EXTRA a 16.500
        assertThat(huevo.get("monto").decimalValue()).isGreaterThanOrEqualTo(new BigDecimal("165000"));
        assertThat(huevo.get("accion").asText()).contains("Deuda nueva");
    }
}
