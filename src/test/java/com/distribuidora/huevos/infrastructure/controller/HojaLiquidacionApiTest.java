package com.distribuidora.huevos.infrastructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
 * Hoja de liquidación del día contra el contexto real con H2. Usa su propia base: para guardar la
 * hoja tiene que guardar el inventario, la ruta y el banco de la jornada activa, y eso no debe
 * cambiar lo que ven los demás tests de esos bloques.
 */
@SpringBootTest(
        properties = {
            "app.username=admin",
            "app.password=clave-de-prueba",
            "spring.datasource.url=jdbc:h2:mem:hoja_liquidacion_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
        })
@AutoConfigureMockMvc
class HojaLiquidacionApiTest {

    private static final String INVENTARIO = "{\"lineas\":["
            + "{\"tipo\":\"EXTRA\",\"precioBase\":16500},{\"tipo\":\"AA\",\"precioBase\":15300},"
            + "{\"tipo\":\"A\",\"precioBase\":15000},{\"tipo\":\"B\",\"precioBase\":14500}],\"excepciones\":[]}";
    private static final String RUTA = "{\"fiados\":[],\"efectivo\":0,\"transferencias\":0,\"reguero\":45000}";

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

    private JsonNode hoja(String fecha) throws Exception {
        return leer(mvc.perform(get("/api/hoja-liquidacion?fecha=" + fecha).header("Authorization", token))
                .andExpect(status().isOk()));
    }

    private static BigDecimal monto(JsonNode hoja, String concepto) {
        for (JsonNode l : hoja.get("lineas")) {
            if (l.get("concepto").asText().equals(concepto)) {
                return l.get("monto").decimalValue();
            }
        }
        throw new AssertionError("Falta el concepto " + concepto);
    }

    @Test
    void exigeLosBloquesDelDiaGuardaYComparaConElAnterior() throws Exception {
        String fecha = leer(mvc.perform(get("/api/jornadas/activa").header("Authorization", token)))
                .get("fecha")
                .asText();
        String menuda = "{\"menudaContada\":1500000,\"reguero\":300000}";

        // Sin inventario, ruta y banco del día la hoja no se guarda
        assertThat(hoja(fecha).get("pendientes").size()).isEqualTo(3);
        enviar(put("/api/hoja-liquidacion?fecha=" + fecha), menuda).andExpect(status().isConflict());
        enviar(put("/api/liquidacion/inventario?fecha=" + fecha), INVENTARIO).andExpect(status().isOk());
        enviar(put("/api/ruta/cierre?fecha=" + fecha), RUTA).andExpect(status().isOk());
        enviar(put("/api/banco?fecha=" + fecha), "{\"saldoInicial\":2000000}").andExpect(status().isOk());

        JsonNode propuesta = hoja(fecha);
        assertThat(propuesta.get("pendientes").size()).isZero();
        assertThat(propuesta.get("regueroRuta").decimalValue()).isEqualByComparingTo("45000");

        // La menuda es obligatoria y no negativa
        enviar(put("/api/hoja-liquidacion?fecha=" + fecha), "{\"menudaContada\":-1,\"reguero\":0}")
                .andExpect(status().isBadRequest());
        enviar(put("/api/hoja-liquidacion?fecha=" + fecha), "{\"reguero\":0}").andExpect(status().isBadRequest());

        JsonNode guardada =
                leer(enviar(put("/api/hoja-liquidacion?fecha=" + fecha), menuda).andExpect(status().isOk()));
        assertThat(guardada.get("guardada").asBoolean()).isTrue();
        assertThat(monto(guardada, "MENUDA_CONTADA")).isEqualByComparingTo("1500000");
        assertThat(monto(guardada, "REGUERO")).isEqualByComparingTo("300000");
        assertThat(guardada.get("total").decimalValue())
                .isEqualByComparingTo(propuesta.get("total").decimalValue().add(new BigDecimal("1800000")));
        assertThat(hoja(fecha).get("desactualizada").asBoolean()).isFalse();

        // Un abono de mayorista cambia lo que deben: la hoja guardada queda desactualizada
        long mayorista = leer(enviar(post("/api/mayoristas"), "{\"nombre\":\"Mayorista Hoja Prueba\"}"))
                .get("id")
                .asLong();
        enviar(post("/api/mayoristas/" + mayorista + "/abonos"), "{\"monto\":10000,\"medioPago\":\"EFECTIVO\"}")
                .andExpect(status().isCreated());
        assertThat(hoja(fecha).get("desactualizada").asBoolean()).isTrue();
        JsonNode recalculada =
                leer(enviar(put("/api/hoja-liquidacion?fecha=" + fecha), menuda).andExpect(status().isOk()));
        assertThat(monto(recalculada, "MAYORISTAS"))
                .isEqualByComparingTo(monto(guardada, "MAYORISTAS").subtract(new BigDecimal("10000")));

        // Aparece en la lista de días guardados, para verla después
        JsonNode fechas = leer(mvc.perform(get("/api/hoja-liquidacion/fechas").header("Authorization", token))
                .andExpect(status().isOk()));
        assertThat(fechas.toString()).contains(fecha);

        // Las monedas de 200, 100 y 50 se escriben una vez; si no se escriben, se arrastran
        JsonNode conEstimadas = leer(enviar(
                        put("/api/hoja-liquidacion?fecha=" + fecha),
                        "{\"menudaContada\":1500000,\"menudaEstimada\":120000,\"reguero\":300000}")
                .andExpect(status().isOk()));
        assertThat(monto(conEstimadas, "MENUDA_ESTIMADA")).isEqualByComparingTo("120000");
        enviar(
                        put("/api/hoja-liquidacion?fecha=" + fecha),
                        "{\"menudaContada\":1500000,\"menudaEstimada\":-1,\"reguero\":0}")
                .andExpect(status().isBadRequest());
        recalculada = conEstimadas;

        // El día siguiente se compara con esta hoja: sin inventario ni menuda, el descuadre es grande
        JsonNode manana = hoja("2099-01-01");
        assertThat(manana.get("anterior").get("fecha").asText()).isEqualTo(fecha);
        // Al otro día se proponen las mismas monedas estimadas
        assertThat(manana.get("menudaEstimadaSugerida").decimalValue()).isEqualByComparingTo("120000");
        assertThat(manana.get("diferencia").decimalValue())
                .isEqualByComparingTo(manana.get("total")
                        .decimalValue()
                        .subtract(recalculada.get("total").decimalValue()));
        // Lo sin explicar es la diferencia menos lo que explica la app (retiros, gastos, mayoristas)
        BigDecimal explicado = BigDecimal.ZERO;
        for (JsonNode e : manana.get("explicado")) {
            explicado = explicado.add(e.get("monto").decimalValue());
        }
        assertThat(manana.get("sinExplicar").decimalValue())
                .isEqualByComparingTo(manana.get("diferencia").decimalValue().subtract(explicado));
        assertThat(manana.get("descuadre").asBoolean()).isTrue();
        // Trae los renglones de la hoja anterior para ver cuál cambió
        assertThat(manana.get("anterior").get("montos").get("MENUDA_CONTADA").decimalValue())
                .isEqualByComparingTo("1500000");
    }

    @Test
    void unaJornadaCerradaNoSeGuarda() throws Exception {
        enviar(put("/api/hoja-liquidacion?fecha=2000-01-01"), "{\"menudaContada\":0,\"reguero\":0}")
                .andExpect(status().isConflict());
        assertThat(hoja("2000-01-01").get("editable").asBoolean()).isFalse();
    }
}
