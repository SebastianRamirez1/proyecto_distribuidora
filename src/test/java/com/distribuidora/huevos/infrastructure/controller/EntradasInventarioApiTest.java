package com.distribuidora.huevos.infrastructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.distribuidora.huevos.domain.entities.EntradaInventario;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.repositories.EntradaInventarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Las cargas a la bodega quedan anotadas con la fecha de la jornada. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class EntradasInventarioApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private EntradaInventarioRepository entradas;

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

    @Test
    void cadaCargaQuedaConLaFechaDeLaJornada() throws Exception {
        LocalDate fecha =
                LocalDate.parse(leer(mvc.perform(get("/api/jornadas/activa").header("Authorization", token)))
                        .get("fecha")
                        .asText());
        int antes = entradas.findByFecha(fecha).size();

        enviar("/api/inventario/cargar", "{\"tipoProducto\":\"AA\",\"cantidad\":7}")
                .andExpect(status().isOk());
        // En la carga de varios tipos solo quedan los que traen canastas
        enviar("/api/inventario/cargar-bulk", "{\"extra\":300,\"aa\":0,\"a\":45,\"b\":0}")
                .andExpect(status().isOk());
        // Una carga rechazada no deja entrada
        enviar("/api/inventario/cargar", "{\"tipoProducto\":\"AA_MEDIA\",\"cantidad\":2}")
                .andExpect(status().isConflict());

        List<EntradaInventario> nuevas = entradas.findByFecha(fecha).subList(antes, antes + 3);
        assertThat(entradas.findByFecha(fecha)).hasSize(antes + 3);
        assertThat(nuevas)
                .extracting(EntradaInventario::fecha, EntradaInventario::tipoProducto, EntradaInventario::cantidad)
                .containsExactly(
                        tuple(fecha, TipoProducto.AA, 7),
                        tuple(fecha, TipoProducto.EXTRA, 300),
                        tuple(fecha, TipoProducto.A, 45));
        assertThat(nuevas).allSatisfy(e -> assertThat(e.registradoEn()).isNotNull());
    }
}
