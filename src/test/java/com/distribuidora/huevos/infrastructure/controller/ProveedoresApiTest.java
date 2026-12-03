package com.distribuidora.huevos.infrastructure.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

/** Flujo completo de deudas con proveedores contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class ProveedoresApiTest {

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

    private long id(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString())
                .get("id")
                .asLong();
    }

    @Test
    void cargoPagoDesdeBancoYAnulacion() throws Exception {
        long id = id(enviar("/api/proveedores", "{\"nombre\":\"Granja Prueba\",\"saldoInicial\":2000000}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldo").value(2000000.0)));

        enviar("/api/proveedores/" + id + "/cargos", "{\"monto\":12000000,\"descripcion\":\"Carro de huevo\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("CARGO"));

        long pagoId = id(enviar("/api/proveedores/" + id + "/pagos", "{\"monto\":5000000,\"desdeBanco\":true}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.desdeBanco").value(true)));

        mvc.perform(get("/api/proveedores").header("Authorization", token))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].saldo").value(9000000.0));

        // No se paga más de lo que se debe
        enviar("/api/proveedores/" + id + "/pagos", "{\"monto\":9000001}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje", containsString("supera")));

        mvc.perform(delete("/api/proveedores/movimientos/" + pagoId).header("Authorization", token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/proveedores/" + id + "/movimientos").header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/proveedores").header("Authorization", token))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].saldo").value(14000000.0));

        enviar("/api/proveedores/" + id + "/desactivar", "").andExpect(status().isConflict());
    }

    @Test
    void validaciones() throws Exception {
        enviar("/api/proveedores", "{\"nombre\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("nombre")));
        enviar("/api/proveedores", "{\"nombre\":\"Granja Repetida\"}").andExpect(status().isCreated());
        enviar("/api/proveedores", "{\"nombre\":\"GRANJA REPETIDA\"}").andExpect(status().isConflict());
        enviar("/api/proveedores/999999/cargos", "{\"monto\":1000}").andExpect(status().isNotFound());
        enviar("/api/proveedores/999999/pagos", "{\"monto\":-5}").andExpect(status().isBadRequest());
    }
}
