package com.distribuidora.huevos.infrastructure.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.distribuidora.huevos.infrastructure.observabilidad.RequestIdFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Contrato de errores de la API (Problem Details, RFC 9457) contra el contexto real con H2.
 *
 * <p>Cubre los casos que antes devolvían 500: ruta inexistente, JSON mal formado y tipo de
 * parámetro inválido.
 */
@SpringBootTest(properties = {"app.username=admin", "app.password=clave-de-prueba"})
@AutoConfigureMockMvc
class ErroresApiTest {

    private static final MediaType PROBLEM = MediaType.APPLICATION_PROBLEM_JSON;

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
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        token = "Bearer " + json.readTree(body).get("token").asText();
    }

    @Test
    void sinTokenDevuelve401ConProblemDetails() throws Exception {
        mvc.perform(get("/api/clientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void credencialesIncorrectasDevuelven401() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"otra\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void cantidadConDecimalesEnUnCampoEnteroSeRechazaEnVezDeTruncarse() throws Exception {
        mvc.perform(post("/api/ventas")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoProducto\":\"AA\",\"cantidad\":1.5,\"tipoPago\":\"EFECTIVO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM));
    }

    @Test
    void rutaInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/no-existe").header("Authorization", token))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void jsonMalFormadoDevuelve400() throws Exception {
        mvc.perform(post("/api/clientes")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void parametroDeTipoInvalidoDevuelve400() throws Exception {
        mvc.perform(get("/api/clientes/abc/estado-cuenta").header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM));
    }

    @Test
    void metodoNoPermitidoDevuelve405() throws Exception {
        mvc.perform(get("/api/auth/login").header("Authorization", token))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM));
    }

    @Test
    void textoDemasiadoLargoDevuelve400ConElCampo() throws Exception {
        String nombre = "x".repeat(101);
        mvc.perform(post("/api/clientes")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + nombre + "\",\"tipo\":\"NORMAL\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.mensaje", containsString("nombre")));
    }

    @Test
    void precioNegativoDevuelve400() throws Exception {
        mvc.perform(post("/api/clientes")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Tienda\",\"tipo\":\"ESPECIAL\",\"precioEspecialExtra\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("precioEspecialExtra")));
    }

    @Test
    void recursoInexistenteDevuelve404DelDominio() throws Exception {
        mvc.perform(get("/api/clientes/999999/estado-cuenta").header("Authorization", token))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
    }

    @Test
    void cadaRespuestaLlevaRequestId() throws Exception {
        mvc.perform(get("/api/clientes").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(header().string(RequestIdFilter.HEADER, matchesPattern("[A-Za-z0-9-]{8,64}")));

        mvc.perform(get("/api/clientes")
                        .header("Authorization", token)
                        .header(RequestIdFilter.HEADER, "peticion-de-prueba-01"))
                .andExpect(header().string(RequestIdFilter.HEADER, "peticion-de-prueba-01"));

        // Un id con caracteres peligrosos (salto de línea) se reemplaza por uno nuevo
        mvc.perform(get("/api/clientes")
                        .header("Authorization", token)
                        .header(RequestIdFilter.HEADER, "malo\nINFO falso"))
                .andExpect(header().string(RequestIdFilter.HEADER, not(containsString("\n"))));
    }
}
