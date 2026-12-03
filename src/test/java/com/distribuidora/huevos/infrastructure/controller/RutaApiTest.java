package com.distribuidora.huevos.infrastructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Barrios y cierre diario de la ruta contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class RutaApiTest {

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

    private JsonNode leer(String url) throws Exception {
        return json.readTree(mvc.perform(get(url).header("Authorization", token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    }

    private ResultActions enviar(MockHttpServletRequestBuilder req, String body) throws Exception {
        return mvc.perform(req.header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private long crearBarrio(String nombre) throws Exception {
        String body = enviar(post("/api/ruta/barrios"), "{\"nombre\":\"" + nombre + "\"}")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private static String cierre(long b1, String t1, long b2, String t2, String efectivo) {
        return "{\"fiados\":[{\"barrioId\":" + b1 + ",\"total\":" + t1 + "},{\"barrioId\":" + b2 + ",\"total\":" + t2
                + "}],\"efectivo\":" + efectivo + ",\"transferencias\":400000,\"reguero\":50000}";
    }

    @Test
    void cierreDelDiaYArrastreDeFiados() throws Exception {
        String fecha = leer("/api/jornadas/activa").get("fecha").asText();
        long norte = crearBarrio("Barrio Norte Prueba");
        long sur = crearBarrio("Barrio Sur Prueba");
        enviar(post("/api/ruta/barrios"), "{\"nombre\":\"barrio norte prueba\"}")
                .andExpect(status().isConflict());

        enviar(put("/api/ruta/cierre?fecha=" + fecha), cierre(norte, "1200000", sur, "800000", "3500000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardado").value(true))
                .andExpect(jsonPath("$.totalFiados").value(2000000))
                .andExpect(jsonPath("$.efectivo").value(3500000))
                .andExpect(jsonPath("$.reguero").value(50000));

        // Renombrar no cambia el histórico; desactivar lo saca de las propuestas futuras
        enviar(put("/api/ruta/barrios/" + sur), "{\"nombre\":\"Barrio Sur Renombrado\"}")
                .andExpect(status().isOk());
        mvc.perform(post("/api/ruta/barrios/" + sur + "/desactivar").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        mvc.perform(get("/api/ruta/cierre?fecha=" + fecha).header("Authorization", token))
                .andExpect(jsonPath("$.fiados[1].barrio").value("Barrio Sur Prueba"))
                .andExpect(jsonPath("$.totalFiados").value(2000000));

        JsonNode futuro = leer("/api/ruta/cierre?fecha=2099-01-01");
        assertThat(futuro.get("guardado").asBoolean()).isFalse();
        assertThat(futuro.get("editable").asBoolean()).isFalse();
        JsonNode fiadoNorte = null;
        for (JsonNode f : futuro.get("fiados")) {
            assertThat(f.get("barrioId").asLong()).isNotEqualTo(sur);
            if (f.get("barrioId").asLong() == norte) {
                fiadoNorte = f;
            }
        }
        assertThat(fiadoNorte).isNotNull();
        assertThat(fiadoNorte.get("total").asDouble()).isEqualTo(1200000.0);
    }

    @Test
    void validaciones() throws Exception {
        String fecha = leer("/api/jornadas/activa").get("fecha").asText();
        long barrio = crearBarrio("Barrio Validacion Prueba");
        long otro = crearBarrio("Barrio Validacion Dos");

        enviar(put("/api/ruta/cierre?fecha=" + fecha), cierre(barrio, "10", otro, "10", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        enviar(put("/api/ruta/cierre?fecha=" + fecha), cierre(barrio, "10", 999999, "10", "0"))
                .andExpect(status().isNotFound());
        enviar(put("/api/ruta/cierre?fecha=" + fecha), cierre(barrio, "10", barrio, "10", "0"))
                .andExpect(status().isBadRequest());
        enviar(put("/api/ruta/cierre?fecha=2000-01-01"), cierre(barrio, "10", otro, "10", "0"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/ruta/cierre?fecha=2000-01-01").header("Authorization", token))
                .andExpect(jsonPath("$.editable").value(false));
    }
}
