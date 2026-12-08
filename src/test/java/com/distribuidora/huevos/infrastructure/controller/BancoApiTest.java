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

/** Hoja de banco del día contra el contexto real con H2. */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class BancoApiTest {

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

    private JsonNode banco(String fecha) throws Exception {
        return leer(mvc.perform(get("/api/banco?fecha=" + fecha).header("Authorization", token))
                .andExpect(status().isOk()));
    }

    private static BigDecimal monto(JsonNode banco, String concepto) {
        for (JsonNode l : banco.get("lineas")) {
            if (l.get("concepto").asText().equals(concepto)) {
                return l.get("monto").decimalValue();
            }
        }
        throw new AssertionError("Falta el concepto " + concepto);
    }

    /** Lo que se les debe hoy a los proveedores activos. */
    private BigDecimal deudaProveedores() throws Exception {
        BigDecimal deuda = BigDecimal.ZERO;
        for (JsonNode p : leer(mvc.perform(get("/api/proveedores").header("Authorization", token)))) {
            if (p.get("activo").asBoolean()) {
                deuda = deuda.add(p.get("saldo").decimalValue());
            }
        }
        return deuda;
    }

    /** El abono automático: el saldo positivo, hasta lo que se debe. */
    private static BigDecimal abonoEsperado(BigDecimal saldo, BigDecimal deuda) {
        return saldo.signum() <= 0 ? BigDecimal.ZERO : saldo.min(deuda);
    }

    @Test
    void calculaGuardaYDetectaCambios() throws Exception {
        String fecha = leer(mvc.perform(get("/api/jornadas/activa").header("Authorization", token)))
                .get("fecha")
                .asText();
        JsonNode antes = banco(fecha);

        long mayorista = leer(enviar(post("/api/mayoristas"), "{\"nombre\":\"Mayorista Banco Prueba\"}"))
                .get("id")
                .asLong();
        enviar(post("/api/mayoristas/" + mayorista + "/abonos"), "{\"monto\":100000,\"medioPago\":\"TRANSFERENCIA\"}")
                .andExpect(status().isCreated());
        enviar(post("/api/mayoristas/" + mayorista + "/abonos"), "{\"monto\":50000,\"medioPago\":\"EFECTIVO\"}")
                .andExpect(status().isCreated());

        long proveedor = leer(enviar(
                        post("/api/proveedores"), "{\"nombre\":\"Proveedor Banco Prueba\",\"saldoInicial\":1000000}"))
                .get("id")
                .asLong();
        enviar(post("/api/proveedores/" + proveedor + "/pagos"), "{\"monto\":30000,\"desdeBanco\":true}")
                .andExpect(status().isCreated());
        enviar(post("/api/proveedores/" + proveedor + "/pagos"), "{\"monto\":20000,\"desdeBanco\":false}")
                .andExpect(status().isCreated());

        JsonNode despues = banco(fecha);
        assertThat(monto(despues, "TRANSFERENCIAS_MAYORISTAS"))
                .isEqualByComparingTo(monto(antes, "TRANSFERENCIAS_MAYORISTAS").add(new BigDecimal("100000")));
        assertThat(monto(despues, "EFECTIVO_MAYORISTAS"))
                .isEqualByComparingTo(monto(antes, "EFECTIVO_MAYORISTAS").add(new BigDecimal("50000")));
        // Solo el pago hecho desde el banco
        assertThat(monto(despues, "PAGOS_PROVEEDORES"))
                .isEqualByComparingTo(monto(antes, "PAGOS_PROVEEDORES").add(new BigDecimal("30000")));
        assertThat(despues.get("guardado").asBoolean()).isFalse();
        assertThat(despues.get("requiereSaldoInicial").asBoolean()).isTrue();

        // La primera hoja necesita el saldo inicial
        enviar(put("/api/banco?fecha=" + fecha), "{}").andExpect(status().isConflict());
        enviar(put("/api/banco?fecha=" + fecha), "{\"saldoInicial\":-1}").andExpect(status().isBadRequest());
        // Al guardar, el saldo positivo se abona solo a las deudas con proveedores
        BigDecimal deuda = deudaProveedores();
        BigDecimal sinAbono = despues.get("saldoFinal").decimalValue().add(new BigDecimal("1000000"));
        BigDecimal abono = abonoEsperado(sinAbono, deuda);
        JsonNode guardado = leer(enviar(put("/api/banco?fecha=" + fecha), "{\"saldoInicial\":1000000}")
                .andExpect(status().isOk()));
        assertThat(guardado.get("guardado").asBoolean()).isTrue();
        assertThat(guardado.get("saldoAnterior").decimalValue()).isEqualByComparingTo("1000000");
        assertThat(abono).isPositive();
        assertThat(guardado.get("saldoFinal").decimalValue()).isEqualByComparingTo(sinAbono.subtract(abono));
        assertThat(monto(guardado, "PAGOS_PROVEEDORES"))
                .isEqualByComparingTo(monto(despues, "PAGOS_PROVEEDORES").add(abono));
        assertThat(deudaProveedores()).isEqualByComparingTo(deuda.subtract(abono));

        // Un abono posterior deja la hoja desactualizada hasta volver a guardar
        enviar(post("/api/mayoristas/" + mayorista + "/abonos"), "{\"monto\":10000,\"medioPago\":\"EFECTIVO\"}")
                .andExpect(status().isCreated());
        assertThat(banco(fecha).get("desactualizado").asBoolean()).isTrue();
        JsonNode recalculado =
                leer(enviar(put("/api/banco?fecha=" + fecha), "{}").andExpect(status().isOk()));
        assertThat(recalculado.get("saldoAnterior").decimalValue()).isEqualByComparingTo("1000000");
        // Los abonos automáticos se rehacen: no se abona dos veces
        BigDecimal sinAbono2 = sinAbono.add(new BigDecimal("10000"));
        BigDecimal abono2 = abonoEsperado(sinAbono2, deuda);
        assertThat(recalculado.get("saldoFinal").decimalValue()).isEqualByComparingTo(sinAbono2.subtract(abono2));
        assertThat(deudaProveedores()).isEqualByComparingTo(deuda.subtract(abono2));
        assertThat(banco(fecha).get("desactualizado").asBoolean()).isFalse();

        // El día siguiente arrastra el saldo final
        JsonNode manana = banco("2099-01-01");
        assertThat(manana.get("requiereSaldoInicial").asBoolean()).isFalse();
        assertThat(manana.get("saldoAnterior").decimalValue())
                .isEqualByComparingTo(recalculado.get("saldoFinal").decimalValue());
    }

    @Test
    void unaJornadaCerradaNoSeGuarda() throws Exception {
        enviar(put("/api/banco?fecha=2000-01-01"), "{\"saldoInicial\":1000}").andExpect(status().isConflict());
        assertThat(banco("2000-01-01").get("editable").asBoolean()).isFalse();
    }
}
