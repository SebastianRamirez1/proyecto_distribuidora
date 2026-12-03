package com.distribuidora.huevos.infrastructure.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Flujo completo de gastos del día contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class GastosApiTest {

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

    private JsonNode getJson(String url) throws Exception {
        return json.readTree(mvc.perform(get(url).header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    }

    @Test
    void registrarListarRestarDelEfectivoYEliminar() throws Exception {
        String fecha = getJson("/api/jornadas/activa").get("fecha").asText();
        String reporte = "/api/reportes/caja?fecha=" + fecha;
        double efectivoAntes = getJson(reporte).get("totalEfectivo").asDouble();

        String creado = mvc.perform(post("/api/gastos")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"concepto\":\"Bolsas\",\"monto\":15000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fecha").value(fecha))
                .andExpect(jsonPath("$.concepto").value("Bolsas"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long id = json.readTree(creado).get("id").asLong();

        mvc.perform(get("/api/gastos").param("fecha", fecha).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")].monto").value(15000.0));

        JsonNode caja = getJson(reporte);
        org.assertj.core.api.Assertions.assertThat(caja.get("totalGastos").asDouble())
                .isGreaterThanOrEqualTo(15000);
        org.assertj.core.api.Assertions.assertThat(caja.get("efectivoNeto").asDouble())
                .isEqualTo(efectivoAntes - caja.get("totalGastos").asDouble());

        mvc.perform(delete("/api/gastos/" + id).header("Authorization", token)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/gastos/" + id).header("Authorization", token)).andExpect(status().isNotFound());
    }

    @Test
    void validaConceptoYMonto() throws Exception {
        mvc.perform(post("/api/gastos")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"concepto\":\"\",\"monto\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("concepto")))
                .andExpect(jsonPath("$.mensaje", containsString("monto")));
    }

    @Test
    void sinTokenNoPermiteRegistrar() throws Exception {
        mvc.perform(post("/api/gastos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"concepto\":\"Bolsas\",\"monto\":1000}"))
                .andExpect(status().isUnauthorized());
    }
}
