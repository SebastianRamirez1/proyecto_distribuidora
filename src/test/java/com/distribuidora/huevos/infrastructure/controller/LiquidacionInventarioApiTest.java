package com.distribuidora.huevos.infrastructure.controller;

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

/** Arqueo y liquidación del inventario contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class LiquidacionInventarioApiTest {

    private static final String URL = "/api/liquidacion/inventario";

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

    private String cuerpo(String contadoA, String excepciones) {
        return "{\"lineas\":["
                + "{\"tipo\":\"EXTRA\",\"precioBase\":16500},"
                + "{\"tipo\":\"AA\",\"precioBase\":15000},"
                + "{\"tipo\":\"A\",\"contado\":" + contadoA + ",\"precioBase\":14000},"
                + "{\"tipo\":\"B\",\"precioBase\":12000}],"
                + "\"excepciones\":" + excepciones + "}";
    }

    @Test
    void propuestaGuardadoYValoracion() throws Exception {
        String fecha = leer("/api/jornadas/activa").get("fecha").asText();
        // Garantiza 10 canastas A en el sistema y 2 en otra ubicación
        mvc.perform(post("/api/inventario/cargar")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tipoProducto\":\"A\",\"cantidad\":10}"));
        long ubicacion = json.readTree(mvc.perform(post("/api/ubicaciones")
                                .header("Authorization", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nombre\":\"Ubicacion Liquidacion\"}"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .get("id")
                .asLong();
        mvc.perform(post("/api/ubicaciones/" + ubicacion + "/movimientos")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"A\",\"cantidad\":2}"));

        JsonNode propuesta = leer(URL + "?fecha=" + fecha);
        double sistemaA = propuesta.get("lineas").get(2).get("sistema").asDouble();
        int ubicacionesA = propuesta.get("lineas").get(2).get("ubicaciones").asInt();
        org.assertj.core.api.Assertions.assertThat(propuesta.get("editable").asBoolean())
                .isTrue();
        org.assertj.core.api.Assertions.assertThat(ubicacionesA).isGreaterThanOrEqualTo(2);

        // Se cuentan 3 A menos de las que dice el sistema; 1 A a precio especial
        double contado = sistemaA - 3;
        double canastas = contado + ubicacionesA;
        double valorEsperado = (canastas - 1) * 14000 + 13000;
        mvc.perform(put(URL).param("fecha", fecha)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(String.valueOf(contado), "[{\"tipo\":\"A\",\"cantidad\":1,\"precio\":13000}]")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardada").value(true))
                .andExpect(jsonPath("$.lineas[2].diferencia").value(-3.0))
                .andExpect(jsonPath("$.lineas[2].valor").value(valorEsperado));

        // Al consultar de nuevo devuelve lo guardado
        mvc.perform(get(URL).param("fecha", fecha).header("Authorization", token))
                .andExpect(jsonPath("$.guardada").value(true))
                .andExpect(jsonPath("$.excepciones.length()").value(1))
                .andExpect(jsonPath("$.lineas[0].precioBase").value(16500.0));
    }

    @Test
    void siSeMueveHuevoDespuesDeGuardarQuedaDesactualizadaConElStockActual() throws Exception {
        String fecha = leer("/api/jornadas/activa").get("fecha").asText();
        long ubicacion = json.readTree(mvc.perform(post("/api/ubicaciones")
                                .header("Authorization", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nombre\":\"Ubicacion Traslado Liquidacion\"}"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .get("id")
                .asLong();
        mvc.perform(put(URL).param("fecha", fecha)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("null", "[]")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desactualizada").value(false));
        int antes = leer(URL + "?fecha=" + fecha)
                .get("lineas")
                .get(1)
                .get("ubicaciones")
                .asInt();

        // Llegan 7 AA a otra ubicación después de guardar
        mvc.perform(post("/api/ubicaciones/" + ubicacion + "/movimientos")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"AA\",\"cantidad\":7}"))
                .andExpect(status().isCreated());

        JsonNode liq = leer(URL + "?fecha=" + fecha);
        org.assertj.core.api.Assertions.assertThat(liq.get("desactualizada").asBoolean())
                .isTrue();
        org.assertj.core.api.Assertions.assertThat(
                        liq.get("lineas").get(1).get("ubicaciones").asInt())
                .isEqualTo(antes + 7);
        org.assertj.core.api.Assertions.assertThat(leer("/api/hoja-liquidacion?fecha=" + fecha)
                        .get("revisar")
                        .toString())
                .contains("INVENTARIO");

        // Al volver a guardar queda al día
        mvc.perform(put(URL).param("fecha", fecha)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("null", "[]")))
                .andExpect(jsonPath("$.desactualizada").value(false));
        org.assertj.core.api.Assertions.assertThat(
                        leer(URL + "?fecha=" + fecha).get("desactualizada").asBoolean())
                .isFalse();
    }

    @Test
    void rechazaDatosInvalidos() throws Exception {
        String fecha = leer("/api/jornadas/activa").get("fecha").asText();
        // Más canastas especiales que canastas
        mvc.perform(put(URL).param("fecha", fecha)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("0", "[{\"tipo\":\"A\",\"cantidad\":999999,\"precio\":1}]")))
                .andExpect(status().isBadRequest());
        // Conteo negativo
        mvc.perform(put(URL).param("fecha", fecha)
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("-1", "[]")))
                .andExpect(status().isBadRequest());
        // Jornada cerrada (fecha sin jornada abierta ni en cierre)
        mvc.perform(put(URL).param("fecha", "2000-01-01")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo("0", "[]")))
                .andExpect(status().isConflict());
        mvc.perform(get(URL).param("fecha", "2000-01-01").header("Authorization", token))
                .andExpect(jsonPath("$.editable").value(false))
                .andExpect(jsonPath("$.guardada").value(false));
    }
}
