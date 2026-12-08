package com.distribuidora.huevos.infrastructure.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Nombres de clientes contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class ClientesApiTest {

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

    private ResultActions crear(String nombre) throws Exception {
        return mvc.perform(post("/api/clientes")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"" + nombre + "\",\"tipo\":\"NORMAL\"}"));
    }

    private ResultActions editar(long id, String nombre) throws Exception {
        return mvc.perform(put("/api/clientes/" + id)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"" + nombre + "\",\"tipo\":\"NORMAL\"}"));
    }

    private long id(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString())
                .get("id")
                .asLong();
    }

    @Test
    void noHayDosClientesConElMismoNombreAunqueCambienMayusculas() throws Exception {
        long rosa = id(crear("Tienda Doña Prueba").andExpect(status().isCreated()));
        crear("tienda doña prueba").andExpect(status().isConflict());
        crear("  TIENDA DOÑA PRUEBA ")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("Ya existe un cliente")));

        long otro = id(crear("Panadería Prueba").andExpect(status().isCreated()));
        // Editar sin cambiar el nombre se puede; ponerle el nombre de otro, no
        editar(rosa, "Tienda Doña Prueba").andExpect(status().isOk());
        editar(otro, "TIENDA doña prueba").andExpect(status().isConflict());
    }
}
