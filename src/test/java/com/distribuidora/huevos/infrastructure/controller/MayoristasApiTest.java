package com.distribuidora.huevos.infrastructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.springframework.test.web.servlet.ResultActions;

/** Flujo completo de mayoristas contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class MayoristasApiTest {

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

    private ResultActions enviar(String url, String cuerpo) throws Exception {
        return mvc.perform(post(url)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    private JsonNode leer(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private double stockAA() throws Exception {
        return leer(mvc.perform(get("/api/inventario").header("Authorization", token)))
                .get("stockAA")
                .asDouble();
    }

    @Test
    void ventaAbonoYAnulacion() throws Exception {
        // Asegura stock suficiente de AA para la venta
        enviar("/api/inventario/cargar", "{\"tipoProducto\":\"AA\",\"cantidad\":100}");
        double stockAntes = stockAA();

        long id = leer(enviar("/api/mayoristas", "{\"nombre\":\"Mayorista Prueba\",\"saldoInicial\":500000}")
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.saldo").value(500000.0)))
                .get("id")
                .asLong();

        long ventaId = leer(enviar(
                                "/api/mayoristas/" + id + "/ventas",
                                "{\"tipoProducto\":\"AA\",\"cantidad\":10,\"precioUnitario\":15800}")
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.monto").value(158000.0)))
                .get("id")
                .asLong();
        assertThat(stockAA()).isEqualTo(stockAntes - 10);

        enviar("/api/mayoristas/" + id + "/abonos", "{\"monto\":200000,\"medioPago\":\"TRANSFERENCIA\"}")
                .andExpect(status().isCreated());

        mvc.perform(get("/api/mayoristas").header("Authorization", token))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].saldo").value(458000.0));
        mvc.perform(get("/api/mayoristas/" + id + "/movimientos").header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(3));

        mvc.perform(delete("/api/mayoristas/movimientos/" + ventaId).header("Authorization", token))
                .andExpect(status().isNoContent());
        assertThat(stockAA()).isEqualTo(stockAntes);
        mvc.perform(get("/api/mayoristas").header("Authorization", token))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].saldo").value(300000.0));

        // Con saldo pendiente no se puede desactivar
        enviar("/api/mayoristas/" + id + "/desactivar", "").andExpect(status().isConflict());
    }

    @Test
    void validacionesYNombreRepetido() throws Exception {
        enviar("/api/mayoristas", "{\"nombre\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("nombre")));
        enviar("/api/mayoristas", "{\"nombre\":\"Repetido\"}").andExpect(status().isCreated());
        enviar("/api/mayoristas", "{\"nombre\":\"repetido\"}").andExpect(status().isConflict());
        enviar("/api/mayoristas/999999/abonos", "{\"monto\":1000,\"medioPago\":\"EFECTIVO\"}")
                .andExpect(status().isNotFound());
    }
}
