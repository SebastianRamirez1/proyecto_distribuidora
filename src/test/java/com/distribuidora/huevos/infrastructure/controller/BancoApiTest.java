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
        // Guardar el banco no le paga a nadie: los abonos a proveedores se registran a mano
        BigDecimal deuda = deudaProveedores();
        assertThat(deuda).isPositive();
        JsonNode guardado = leer(enviar(put("/api/banco?fecha=" + fecha), "{\"saldoInicial\":1000000}")
                .andExpect(status().isOk()));
        assertThat(guardado.get("guardado").asBoolean()).isTrue();
        assertThat(guardado.get("saldoAnterior").decimalValue()).isEqualByComparingTo("1000000");
        assertThat(guardado.get("saldoFinal").decimalValue())
                .isEqualByComparingTo(despues.get("saldoFinal").decimalValue().add(new BigDecimal("1000000")));
        assertThat(monto(guardado, "PAGOS_PROVEEDORES")).isEqualByComparingTo(monto(despues, "PAGOS_PROVEEDORES"));
        assertThat(deudaProveedores()).isEqualByComparingTo(deuda);

        // Un abono posterior deja la hoja desactualizada hasta volver a guardar
        enviar(post("/api/mayoristas/" + mayorista + "/abonos"), "{\"monto\":10000,\"medioPago\":\"EFECTIVO\"}")
                .andExpect(status().isCreated());
        JsonNode desactualizado = banco(fecha);
        assertThat(desactualizado.get("desactualizado").asBoolean()).isTrue();
        // Lo guardado sigue igual, pero lo disponible ya cuenta el abono (y un pago desde el banco lo baja)
        assertThat(desactualizado.get("saldoFinal").decimalValue())
                .isEqualByComparingTo(guardado.get("saldoFinal").decimalValue());
        assertThat(desactualizado.get("disponible").decimalValue())
                .isEqualByComparingTo(guardado.get("saldoFinal").decimalValue().add(new BigDecimal("10000")));
        enviar(post("/api/proveedores/" + proveedor + "/pagos"), "{\"monto\":4000,\"desdeBanco\":true}")
                .andExpect(status().isCreated());
        assertThat(banco(fecha).get("disponible").decimalValue())
                .isEqualByComparingTo(guardado.get("saldoFinal").decimalValue().add(new BigDecimal("6000")));
        JsonNode recalculado =
                leer(enviar(put("/api/banco?fecha=" + fecha), "{}").andExpect(status().isOk()));
        assertThat(recalculado.get("saldoAnterior").decimalValue()).isEqualByComparingTo("1000000");
        assertThat(recalculado.get("saldoFinal").decimalValue())
                .isEqualByComparingTo(guardado.get("saldoFinal").decimalValue().add(new BigDecimal("6000")));
        assertThat(recalculado.get("disponible").decimalValue())
                .isEqualByComparingTo(recalculado.get("saldoFinal").decimalValue());
        assertThat(deudaProveedores()).isEqualByComparingTo(deuda.subtract(new BigDecimal("4000")));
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
