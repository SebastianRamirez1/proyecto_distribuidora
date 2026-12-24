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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Huevo dañado y repuesto, contra el contexto real. Base H2 propia: guarda hojas de dos jornadas y
 * eso no debe cambiar lo que ven los demás tests.
 */
@SpringBootTest(
        properties = {
            "app.username=admin",
            "app.password=clave-de-prueba",
            "spring.datasource.url=jdbc:h2:mem:mermas_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
        })
@AutoConfigureMockMvc
class MermaApiTest {

    private static final String INVENTARIO = "{\"lineas\":["
            + "{\"tipo\":\"EXTRA\",\"precioBase\":16500},{\"tipo\":\"AA\",\"precioBase\":15300},"
            + "{\"tipo\":\"A\",\"precioBase\":15000},{\"tipo\":\"B\",\"precioBase\":14500}],\"excepciones\":[]}";
    private static final String SIN_RUTA = "{\"fiados\":[],\"efectivo\":0,\"transferencias\":0,\"reguero\":0}";
    private static final String MENUDA = "{\"menudaContada\":500000,\"menudaEstimada\":100000,\"reguero\":80000}";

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

    private JsonNode consultar(String url) throws Exception {
        return leer(mvc.perform(get(url).header("Authorization", token)).andExpect(status().isOk()));
    }

    private double stock(String campo) throws Exception {
        return consultar("/api/inventario").get(campo).asDouble();
    }

    private String jornadaActiva() throws Exception {
        return consultar("/api/jornadas/activa").get("fecha").asText();
    }

    private void cargar(String tipo, int cantidad) throws Exception {
        enviar(post("/api/inventario/cargar"), "{\"tipoProducto\":\"" + tipo + "\",\"cantidad\":" + cantidad + "}")
                .andExpect(status().isOk());
    }

    private static String merma(String motivo, String tipo, int cantidad, Long ubicacionId) {
        return "{\"motivo\":\"" + motivo + "\",\"tipoProducto\":\"" + tipo + "\",\"cantidad\":" + cantidad
                + ",\"ubicacionId\":" + ubicacionId + "}";
    }

    /** Anota en la jornada abierta (sin fecha) y devuelve el id. */
    private long anotar(String motivo, String tipo, int cantidad, Long ubicacionId) throws Exception {
        return leer(enviar(post("/api/mermas"), merma(motivo, tipo, cantidad, ubicacionId))
                        .andExpect(status().isCreated()))
                .get("id")
                .asLong();
    }

    private ResultActions anular(long id) throws Exception {
        return mvc.perform(delete("/api/mermas/" + id).header("Authorization", token));
    }

    private JsonNode liquidar(String fecha) throws Exception {
        enviar(put("/api/liquidacion/inventario?fecha=" + fecha), INVENTARIO).andExpect(status().isOk());
        enviar(put("/api/ruta/cierre?fecha=" + fecha), SIN_RUTA).andExpect(status().isOk());
        enviar(put("/api/banco?fecha=" + fecha), "{\"saldoInicial\":2000000}").andExpect(status().isOk());
        return leer(enviar(put("/api/hoja-liquidacion?fecha=" + fecha), MENUDA).andExpect(status().isOk()));
    }

    private static BigDecimal explicado(JsonNode hoja, String motivo) {
        for (JsonNode e : hoja.get("explicado")) {
            if (e.get("motivo").asText().equals(motivo)) {
                return e.get("monto").decimalValue();
            }
        }
        return BigDecimal.ZERO;
    }

    @Test
    void laHojaExplicaElHuevoDanadoYElRepuesto() throws Exception {
        cargar("EXTRA", 50);
        String ayer = jornadaActiva();
        BigDecimal totalAyer = liquidar(ayer).get("total").decimalValue();
        enviar(post("/api/jornadas/liquidar"), "").andExpect(status().is2xxSuccessful());
        String hoy = jornadaActiva();
        assertThat(hoy).isNotEqualTo(ayer);

        // Se dañan 10 canastas: el inventario baja 165.000 y no es un descuadre
        anotar("PODRIDO", "EXTRA", 10, null);
        JsonNode hoja = liquidar(hoy);
        assertThat(hoja.get("total").decimalValue()).isEqualByComparingTo(totalAyer.subtract(new BigDecimal("165000")));
        assertThat(explicado(hoja, "MERMAS")).isEqualByComparingTo("-165000");
        assertThat(hoja.get("sinExplicar").decimalValue()).isEqualByComparingTo("0");
        assertThat(hoja.get("descuadre").asBoolean()).isFalse();

        // El proveedor repone 8: hay que volver a guardar el inventario y la hoja sigue cuadrando
        anotar("REPUESTO", "EXTRA", 8, null);
        assertThat(consultar("/api/hoja-liquidacion?fecha=" + hoy)
                        .get("revisar")
                        .toString())
                .contains("INVENTARIO");
        JsonNode conRepuesto = liquidar(hoy);
        assertThat(explicado(conRepuesto, "MERMAS")).isEqualByComparingTo("-33000");
        assertThat(conRepuesto.get("sinExplicar").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void cadaMotivoMueveElInventarioYAnularLoDevuelve() throws Exception {
        cargar("AA", 20);
        double antes = stock("stockAA");

        long cambio = anotar("CAMBIO_CLIENTE", "AA", 2, null);
        assertThat(stock("stockAA")).isEqualTo(antes - 2);
        long media = anotar("ROTO", "AA_MEDIA", 1, null);
        assertThat(stock("stockAA")).isEqualTo(antes - 2.5);
        long repuesto = anotar("REPUESTO", "AA", 3, null);
        assertThat(stock("stockAA")).isEqualTo(antes + 0.5);

        // Sin fecha se consulta lo de la jornada abierta, en orden
        JsonNode lista = consultar("/api/mermas");
        assertThat(lista.findValuesAsText("id"))
                .containsSubsequence(String.valueOf(cambio), String.valueOf(media), String.valueOf(repuesto));
        assertThat(lista.get(0).get("fecha").asText()).isEqualTo(jornadaActiva());

        anular(repuesto).andExpect(status().isNoContent());
        anular(media).andExpect(status().isNoContent());
        anular(cambio).andExpect(status().isNoContent());
        assertThat(stock("stockAA")).isEqualTo(antes);
        // Ya anulada: no se devuelve dos veces
        anular(cambio).andExpect(status().isNotFound());
    }

    @Test
    void elHuevoDanadoDeOtraUbicacionNoTocaLaBodega() throws Exception {
        cargar("A", 10);
        long ubicacion = leer(enviar(post("/api/ubicaciones"), "{\"nombre\":\"Minibodega Mermas Prueba\"}"))
                .get("id")
                .asLong();
        enviar(
                        post("/api/ubicaciones/" + ubicacion + "/movimientos"),
                        "{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"A\",\"cantidad\":6,\"conBodega\":true}")
                .andExpect(status().is2xxSuccessful());
        double bodega = stock("stockA");

        anotar("ROTO", "A", 4, ubicacion);

        assertThat(stock("stockA")).isEqualTo(bodega);
        assertThat(consultar("/api/ubicaciones").toString()).contains("\"stockA\":2");
        // Allá no hay más: el servidor no deja sacar lo que no existe
        enviar(post("/api/mermas"), merma("ROTO", "A", 3, ubicacion)).andExpect(status().isBadRequest());
        // Fuera de la bodega solo hay canastas enteras
        enviar(post("/api/mermas"), merma("ROTO", "EXTRA_MEDIA", 1, ubicacion)).andExpect(status().isBadRequest());
        enviar(post("/api/mermas"), merma("ROTO", "A", 1, 999999L)).andExpect(status().isNotFound());
    }

    @Test
    void validaciones() throws Exception {
        mvc.perform(get("/api/mermas")).andExpect(status().isUnauthorized());
        double antes = stock("stockB");
        enviar(post("/api/mermas"), merma("ROTO", "B", 0, null)).andExpect(status().isBadRequest());
        enviar(post("/api/mermas"), merma("ROTO", "B", -2, null)).andExpect(status().isBadRequest());
        enviar(post("/api/mermas"), merma("REGALADO", "B", 1, null)).andExpect(status().isBadRequest());
        enviar(post("/api/mermas"), "{\"motivo\":\"ROTO\",\"tipoProducto\":\"B\",\"cantidad\":1.5}")
                .andExpect(status().isBadRequest());
        enviar(post("/api/mermas"), "{\"cantidad\":1}").andExpect(status().isBadRequest());
        enviar(post("/api/mermas"), merma("ROTO", "B", 99999, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        enviar(
                        post("/api/mermas"),
                        "{\"motivo\":\"ROTO\",\"tipoProducto\":\"B\",\"cantidad\":1,\"nota\":\"" + "x".repeat(101)
                                + "\"}")
                .andExpect(status().isBadRequest());
        enviar(post("/api/mermas?fecha=2000-01-01"), merma("ROTO", "B", 1, null))
                .andExpect(status().isConflict());
        anular(999999).andExpect(status().isNotFound());
        assertThat(stock("stockB")).isEqualTo(antes);
    }
}
