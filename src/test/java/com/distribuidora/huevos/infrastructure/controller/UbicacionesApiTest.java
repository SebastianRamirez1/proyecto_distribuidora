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

/** Flujo completo de ubicaciones contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class UbicacionesApiTest {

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

    private int stockBodegaB() throws Exception {
        return leer(mvc.perform(get("/api/inventario").header("Authorization", token)))
                .get("stockB")
                .asInt();
    }

    @Test
    void descargaDirectaTrasladoABodegaYAnulacion() throws Exception {
        long id = leer(enviar("/api/ubicaciones", "{\"nombre\":\"Minibodega Prueba\"}")
                        .andExpect(status().isCreated()))
                .get("id")
                .asLong();
        String url = "/api/ubicaciones/" + id + "/movimientos";
        int bodegaAntes = stockBodegaB();

        // Al descargar un carro se dejan 30 B en la minibodega: la bodega no cambia
        enviar(url, "{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"B\",\"cantidad\":30,\"descripcion\":\"Descarga\"}")
                .andExpect(status().isCreated());
        assertThat(stockBodegaB()).isEqualTo(bodegaAntes);

        // Se pasan 10 B a la bodega principal
        long trasladoId = leer(enviar(
                                url, "{\"tipo\":\"SALIDA\",\"tipoProducto\":\"B\",\"cantidad\":10,\"conBodega\":true}")
                        .andExpect(status().isCreated()))
                .get("id")
                .asLong();
        assertThat(stockBodegaB()).isEqualTo(bodegaAntes + 10);
        mvc.perform(get("/api/ubicaciones").header("Authorization", token))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].stockB").value(20));

        // No se puede sacar más de lo que hay
        enviar(url, "{\"tipo\":\"SALIDA\",\"tipoProducto\":\"B\",\"cantidad\":21}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("Minibodega Prueba")));

        // Anular el traslado devuelve todo a como estaba
        mvc.perform(delete("/api/ubicaciones/movimientos/" + trasladoId).header("Authorization", token))
                .andExpect(status().isNoContent());
        assertThat(stockBodegaB()).isEqualTo(bodegaAntes);
        mvc.perform(get(url).header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(1));

        enviar("/api/ubicaciones/" + id + "/desactivar", "").andExpect(status().isConflict());
    }

    @Test
    void validaciones() throws Exception {
        enviar("/api/ubicaciones", "{\"nombre\":\"\"}").andExpect(status().isBadRequest());
        enviar("/api/ubicaciones", "{\"nombre\":\"Casa Prueba\"}").andExpect(status().isCreated());
        enviar("/api/ubicaciones", "{\"nombre\":\"casa prueba\"}").andExpect(status().isConflict());
        enviar("/api/ubicaciones/999999/movimientos", "{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"A\",\"cantidad\":1}")
                .andExpect(status().isNotFound());
        enviar("/api/ubicaciones/999999/movimientos", "{\"tipoProducto\":\"A\",\"cantidad\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("tipo")));
    }
}
