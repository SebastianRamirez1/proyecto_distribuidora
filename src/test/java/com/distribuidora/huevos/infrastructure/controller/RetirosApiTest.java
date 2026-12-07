package com.distribuidora.huevos.infrastructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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

/** Retiros del dueño y su efecto en la hoja de banco, contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class RetirosApiTest {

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

    private JsonNode leer(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private ResultActions retirar(String fecha, String body) throws Exception {
        return mvc.perform(post("/api/retiros?fecha=" + fecha)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /**
     * Monto del concepto en el banco del día con lo registrado ahora. Si otro test ya guardó ese
     * banco, se vuelve a guardar para recalcularlo; si no, basta el cálculo (no se crea el banco del
     * día, para no cambiar lo que esperan otros tests).
     */
    private BigDecimal enBanco(String fecha, String concepto) throws Exception {
        JsonNode banco = leer(mvc.perform(get("/api/banco?fecha=" + fecha).header("Authorization", token)));
        if (banco.get("guardado").asBoolean()) {
            banco = leer(mvc.perform(put("/api/banco?fecha=" + fecha)
                            .header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isOk()));
        }
        for (JsonNode l : banco.get("lineas")) {
            if (l.get("concepto").asText().equals(concepto)) {
                assertThat(l.get("suma").asBoolean()).isFalse();
                return l.get("monto").decimalValue();
            }
        }
        throw new AssertionError("Falta el concepto " + concepto);
    }

    @Test
    void losRetirosRestanEnElBancoSegunDeDondeSalen() throws Exception {
        String fecha = leer(mvc.perform(get("/api/jornadas/activa").header("Authorization", token)))
                .get("fecha")
                .asText();
        BigDecimal efectivoAntes = enBanco(fecha, "RETIROS_EFECTIVO");
        BigDecimal bancoAntes = enBanco(fecha, "RETIROS_BANCO");

        long id = leer(retirar(fecha, "{\"origen\":\"EFECTIVO\",\"concepto\":\"Retiro del dueño\",\"monto\":200000}")
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.concepto").value("Retiro del dueño")))
                .get("id")
                .asLong();
        retirar(fecha, "{\"origen\":\"BANCO\",\"concepto\":\"Pago arriendo\",\"monto\":1500000}")
                .andExpect(status().isCreated());

        assertThat(enBanco(fecha, "RETIROS_EFECTIVO"))
                .isEqualByComparingTo(efectivoAntes.add(BigDecimal.valueOf(200000)));
        assertThat(enBanco(fecha, "RETIROS_BANCO")).isEqualByComparingTo(bancoAntes.add(BigDecimal.valueOf(1500000)));
        mvc.perform(get("/api/retiros?fecha=" + fecha).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[?(@.concepto == 'Pago arriendo')].origen").value("BANCO"));

        mvc.perform(delete("/api/retiros/" + id).header("Authorization", token)).andExpect(status().isNoContent());
        assertThat(enBanco(fecha, "RETIROS_EFECTIVO")).isEqualByComparingTo(efectivoAntes);
        mvc.perform(get("/api/hoja-liquidacion?fecha=" + fecha).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retiros").exists());
    }

    @Test
    void validaciones() throws Exception {
        String fecha = leer(mvc.perform(get("/api/jornadas/activa").header("Authorization", token)))
                .get("fecha")
                .asText();
        retirar(fecha, "{\"origen\":\"BANCO\",\"concepto\":\" \",\"monto\":1000}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        retirar(fecha, "{\"origen\":\"BANCO\",\"concepto\":\"x\",\"monto\":0}").andExpect(status().isBadRequest());
        retirar(fecha, "{\"concepto\":\"x\",\"monto\":1000}").andExpect(status().isBadRequest());
        retirar("2000-01-01", "{\"origen\":\"BANCO\",\"concepto\":\"x\",\"monto\":1000}")
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/retiros/999999").header("Authorization", token))
                .andExpect(status().isNotFound());
    }
}
