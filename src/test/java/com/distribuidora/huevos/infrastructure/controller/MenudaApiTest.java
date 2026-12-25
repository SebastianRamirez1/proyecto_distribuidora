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
 * Pagos en monedas y cambios de monedas por billetes, contra el contexto real. Base H2 propia:
 * guarda hojas de dos jornadas y eso no debe cambiar lo que ven los demás tests.
 */
@SpringBootTest(
        properties = {
            "app.username=admin",
            "app.password=clave-de-prueba",
            "spring.datasource.url=jdbc:h2:mem:menuda_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
        })
@AutoConfigureMockMvc
class MenudaApiTest {

    private static final String INVENTARIO = "{\"lineas\":["
            + "{\"tipo\":\"EXTRA\",\"precioBase\":16500},{\"tipo\":\"AA\",\"precioBase\":15300},"
            + "{\"tipo\":\"A\",\"precioBase\":15000},{\"tipo\":\"B\",\"precioBase\":14500}],\"excepciones\":[]}";
    private static final String SIN_RUTA = "{\"fiados\":[],\"efectivo\":0,\"transferencias\":0,\"reguero\":0}";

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

    private String jornadaActiva() throws Exception {
        return consultar("/api/jornadas/activa").get("fecha").asText();
    }

    private ResultActions anotar(String fecha, String tipo, String lugar, long monto) throws Exception {
        return enviar(
                post("/api/menuda?fecha=" + fecha),
                "{\"tipo\":\"" + tipo + "\",\"lugar\":\"" + lugar + "\",\"monto\":" + monto + "}");
    }

    private JsonNode guardarBanco(String fecha, String body) throws Exception {
        return leer(enviar(put("/api/banco?fecha=" + fecha), body).andExpect(status().isOk()));
    }

    private JsonNode guardarHoja(String fecha, String menuda) throws Exception {
        return leer(enviar(put("/api/hoja-liquidacion?fecha=" + fecha), menuda).andExpect(status().isOk()));
    }

    private static BigDecimal monto(JsonNode conLineas, String concepto) {
        for (JsonNode l : conLineas.get("lineas")) {
            if (l.get("concepto").asText().equals(concepto)) {
                return l.get("monto").decimalValue();
            }
        }
        throw new AssertionError("Falta el concepto " + concepto);
    }

    private static JsonNode hallazgo(JsonNode hoja, String tipo) {
        for (JsonNode h : hoja.get("diagnostico")) {
            if (h.get("tipo").asText().equals(tipo)) {
                return h;
            }
        }
        return null;
    }

    @Test
    void unPagoEnMonedasNoSeCuentaDosVeces() throws Exception {
        String ayer = jornadaActiva();
        enviar(put("/api/liquidacion/inventario?fecha=" + ayer), INVENTARIO).andExpect(status().isOk());
        enviar(put("/api/ruta/cierre?fecha=" + ayer), SIN_RUTA).andExpect(status().isOk());
        guardarBanco(ayer, "{\"saldoInicial\":2000000}");
        guardarHoja(ayer, "{\"menudaContada\":500000,\"menudaEstimada\":100000,\"reguero\":80000}");
        enviar(post("/api/jornadas/liquidar"), "").andExpect(status().is2xxSuccessful());

        // Hoy un mayorista paga 120.000, todo en monedas, y la bolsa se guarda en el contado (C)
        String hoy = jornadaActiva();
        assertThat(hoy).isNotEqualTo(ayer);
        long mayorista = leer(enviar(post("/api/mayoristas"), "{\"nombre\":\"Mayorista Monedas Prueba\"}"))
                .get("id")
                .asLong();
        enviar(post("/api/mayoristas/" + mayorista + "/abonos"), "{\"monto\":120000,\"medioPago\":\"EFECTIVO\"}")
                .andExpect(status().isCreated());
        enviar(put("/api/liquidacion/inventario?fecha=" + hoy), INVENTARIO).andExpect(status().isOk());
        enviar(put("/api/ruta/cierre?fecha=" + hoy), SIN_RUTA).andExpect(status().isOk());
        guardarBanco(hoy, "{}");
        String contado = "{\"menudaContada\":620000,\"menudaEstimada\":100000,\"reguero\":80000}";

        // Sin anotarlo, esa plata está en el efectivo del día y otra vez en C: sobran 120.000
        JsonNode sinAnotar = guardarHoja(hoy, contado);
        assertThat(sinAnotar.get("sinExplicar").decimalValue()).isEqualByComparingTo("120000");
        assertThat(sinAnotar.get("descuadre").asBoolean()).isTrue();
        JsonNode aviso = hallazgo(sinAnotar, "MENUDA_NO_CUADRA");
        assertThat(aviso).as("aviso de la menuda").isNotNull();
        assertThat(aviso.get("donde").asText()).isEqualTo("MONEDAS");
        assertThat(aviso.get("monto").decimalValue()).isEqualByComparingTo("120000");

        // Al anotarlo sale del efectivo del día: hay que volver a guardar el banco
        long id = leer(anotar(hoy, "ENTRA", "MENUDA_CONTADA", 120000).andExpect(status().isCreated()))
                .get("id")
                .asLong();
        JsonNode porGuardar = consultar("/api/hoja-liquidacion?fecha=" + hoy);
        assertThat(porGuardar.get("revisar").toString()).contains("BANCO");
        assertThat(porGuardar.get("monedas").get("MENUDA_CONTADA").decimalValue())
                .isEqualByComparingTo("120000");
        JsonNode banco = guardarBanco(hoy, "{}");
        assertThat(monto(banco, "MONEDAS_A_MENUDA")).isEqualByComparingTo("120000");
        assertThat(banco.get("saldoFinal").decimalValue()).isEqualByComparingTo("2000000");

        JsonNode anotada = guardarHoja(hoy, contado);
        // Anotadas pero sin contarlas en C, faltan: el aviso lo dice
        JsonNode sinContar = guardarHoja(hoy, "{\"menudaContada\":500000,\"menudaEstimada\":100000,\"reguero\":80000}");
        assertThat(sinContar.get("sinExplicar").decimalValue()).isEqualByComparingTo("-120000");
        assertThat(hallazgo(sinContar, "MENUDA_NO_CUADRA").get("accion").asText())
                .contains("contadas en C o R");
        anotada = guardarHoja(hoy, contado);
        assertThat(anotada.get("sinExplicar").decimalValue()).isEqualByComparingTo("0");
        assertThat(anotada.get("descuadre").asBoolean()).isFalse();
        assertThat(hallazgo(anotada, "MENUDA_NO_CUADRA")).isNull();

        // Si se borra, el efectivo vuelve a tener esa plata
        mvc.perform(delete("/api/menuda/" + id).header("Authorization", token)).andExpect(status().isNoContent());
        assertThat(monto(guardarBanco(hoy, "{}"), "MONEDAS_A_MENUDA")).isEqualByComparingTo("0");

        // Lo que entra al tarro que no se cuenta sube solo lo que se propone para él
        anotar(hoy, "ENTRA", "MENUDA_ESTIMADA", 30000).andExpect(status().isCreated());
        anotar(hoy, "SALE", "MENUDA_ESTIMADA", 10000).andExpect(status().isCreated());
        guardarBanco(hoy, "{}");
        assertThat(consultar("/api/hoja-liquidacion?fecha=" + hoy)
                        .get("menudaEstimadaSugerida")
                        .decimalValue())
                .isEqualByComparingTo("120000");
        assertThat(monto(guardarHoja(hoy, "{\"menudaContada\":500000,\"reguero\":80000}"), "MENUDA_ESTIMADA"))
                .isEqualByComparingTo("120000");
    }

    @Test
    void cambiarMonedasPorBilletesSubeElEfectivoDelDia() throws Exception {
        String fecha = jornadaActiva();
        JsonNode antes = consultar("/api/banco?fecha=" + fecha);

        long id = leer(enviar(
                                post("/api/menuda?fecha=" + fecha),
                                "{\"tipo\":\"SALE\",\"lugar\":\"REGUERO\",\"monto\":50000,\"nota\":\"Favor a un cliente\"}")
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.nota").value("Favor a un cliente")))
                .get("id")
                .asLong();

        JsonNode despues = consultar("/api/banco?fecha=" + fecha);
        assertThat(despues.get("disponible").decimalValue())
                .isEqualByComparingTo(antes.get("disponible").decimalValue().add(new BigDecimal("50000")));
        mvc.perform(get("/api/menuda?fecha=" + fecha).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")].lugar").value("REGUERO"));

        mvc.perform(delete("/api/menuda/" + id).header("Authorization", token)).andExpect(status().isNoContent());
        assertThat(consultar("/api/banco?fecha=" + fecha).get("disponible").decimalValue())
                .isEqualByComparingTo(antes.get("disponible").decimalValue());
    }

    @Test
    void validaciones() throws Exception {
        String fecha = jornadaActiva();
        mvc.perform(get("/api/menuda?fecha=" + fecha)).andExpect(status().isUnauthorized());
        // Solo se guardan en la menuda: C, R o el tarro de monedas pequeñas
        anotar(fecha, "ENTRA", "BANCO", 1000)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        anotar(fecha, "ENTRA", "REGUERO", 0).andExpect(status().isBadRequest());
        anotar(fecha, "ENTRA", "REGUERO", -5000).andExpect(status().isBadRequest());
        anotar(fecha, "PRESTAMO", "REGUERO", 1000).andExpect(status().isBadRequest());
        enviar(post("/api/menuda?fecha=" + fecha), "{\"monto\":1000}").andExpect(status().isBadRequest());
        enviar(
                        post("/api/menuda?fecha=" + fecha),
                        "{\"tipo\":\"ENTRA\",\"lugar\":\"REGUERO\",\"monto\":1000,\"nota\":\"" + "x".repeat(101)
                                + "\"}")
                .andExpect(status().isBadRequest());
        anotar("2000-01-01", "ENTRA", "REGUERO", 1000).andExpect(status().isConflict());
        mvc.perform(delete("/api/menuda/999999").header("Authorization", token)).andExpect(status().isNotFound());
    }
}
