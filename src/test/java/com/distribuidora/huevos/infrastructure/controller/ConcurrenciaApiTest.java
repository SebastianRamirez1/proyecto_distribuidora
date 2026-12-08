package com.distribuidora.huevos.infrastructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Peticiones que llegan a la vez (doble clic, dos celulares vendiendo): ninguna puede vender huevo que
 * ya se vendió ni abonar plata que ya se abonó.
 */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class ConcurrenciaApiTest {

    private static final int PETICIONES = 10;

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

    private JsonNode leer(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    /** Lanza la misma petición {@link #PETICIONES} veces a la vez y devuelve los códigos HTTP. */
    private List<Integer> aLaVez(String url, String cuerpo) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(PETICIONES);
        CountDownLatch salida = new CountDownLatch(1);
        List<Callable<Integer>> tareas = new ArrayList<>();
        for (int i = 0; i < PETICIONES; i++) {
            tareas.add(() -> {
                salida.await();
                return enviar(url, cuerpo).andReturn().getResponse().getStatus();
            });
        }
        var futuros = tareas.stream().map(hilos::submit).toList();
        salida.countDown();
        List<Integer> codigos = new ArrayList<>();
        for (var f : futuros) {
            codigos.add(f.get(60, TimeUnit.SECONDS));
        }
        hilos.shutdown();
        Collections.sort(codigos);
        return codigos;
    }

    @Test
    void ventasSimultaneasNoVendenMasDeLoQueHay() throws Exception {
        long id = leer(enviar("/api/ubicaciones", "{\"nombre\":\"Bodega Concurrencia\"}")
                        .andExpect(status().isCreated()))
                .get("id")
                .asLong();
        enviar(
                        "/api/ubicaciones/" + id + "/movimientos",
                        "{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"B\",\"cantidad\":30}")
                .andExpect(status().isCreated());

        // 10 ventas de 5 B a la vez con 30 B: solo caben 6
        List<Integer> codigos = aLaVez(
                "/api/ventas",
                "{\"tipoProducto\":\"B\",\"cantidad\":5,\"precioManual\":13000,\"tipoPago\":\"EFECTIVO\",\"ubicacionId\":"
                        + id + "}");

        assertThat(codigos.stream().filter(c -> c == 201).count()).isEqualTo(6);
        assertThat(codigos.stream().filter(c -> c == 400).count()).isEqualTo(4);
        JsonNode ubicaciones = leer(mvc.perform(get("/api/ubicaciones").header("Authorization", token)));
        for (JsonNode u : ubicaciones) {
            if (u.get("id").asLong() == id) {
                assertThat(u.get("stockB").asInt()).isZero();
            }
        }
    }

    @Test
    void abonosSimultaneosNoPasanDeLaDeuda() throws Exception {
        long clienteId = leer(enviar("/api/clientes", "{\"nombre\":\"Cliente Doble Clic\",\"tipo\":\"NORMAL\"}")
                        .andExpect(status().isCreated()))
                .get("id")
                .asLong();
        long ubicacionId = leer(enviar("/api/ubicaciones", "{\"nombre\":\"Bodega Doble Clic\"}")
                        .andExpect(status().isCreated()))
                .get("id")
                .asLong();
        enviar(
                        "/api/ubicaciones/" + ubicacionId + "/movimientos",
                        "{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"A\",\"cantidad\":1}")
                .andExpect(status().isCreated());
        JsonNode venta = leer(enviar(
                        "/api/ventas",
                        "{\"clienteId\":" + clienteId + ",\"tipoProducto\":\"A\",\"cantidad\":1,"
                                + "\"precioManual\":14000,\"tipoPago\":\"FIADO\",\"ubicacionId\":" + ubicacionId
                                + "}")
                .andExpect(status().isCreated()));
        String total = venta.get("total").asText();

        // El mismo abono por el total, 10 veces a la vez: solo uno entra
        List<Integer> codigos = aLaVez(
                "/api/ventas/abono",
                "{\"clienteId\":" + clienteId + ",\"monto\":" + total + ",\"medioPago\":\"EFECTIVO\"}");

        assertThat(codigos.stream().filter(c -> c == 200).count()).isEqualTo(1);
        JsonNode credito = leer(mvc.perform(get("/api/creditos/" + clienteId).header("Authorization", token)));
        assertThat(credito.get("montoPagado").asDouble())
                .isEqualTo(venta.get("total").asDouble());
        assertThat(credito.get("saldoPendiente").asDouble()).isZero();
    }
}
