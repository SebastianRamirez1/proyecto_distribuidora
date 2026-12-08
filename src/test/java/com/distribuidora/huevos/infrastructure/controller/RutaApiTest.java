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

    @Test
    void cargaYDevolucionDelCarroDesdeUnaUbicacion() throws Exception {
        String fecha = leer("/api/jornadas/activa").get("fecha").asText();
        long ubicacion = json.readTree(enviar(post("/api/ubicaciones"), "{\"nombre\":\"Bodega Carro Prueba\"}")
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .get("id")
                .asLong();
        enviar(
                        post("/api/ubicaciones/" + ubicacion + "/movimientos"),
                        "{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"B\",\"cantidad\":20,\"conBodega\":false}")
                .andExpect(status().isCreated());
        String carro = "/api/ruta/carro?fecha=" + fecha;
        int antes = leer(carro).get("movimientos").size();

        String cargado = enviar(
                        post(carro),
                        "{\"tipo\":\"CARGA\",\"tipoProducto\":\"B\",\"cantidad\":12,\"ubicacionId\":" + ubicacion + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.editable").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(json.readTree(cargado).get("movimientos").size()).isEqualTo(antes + 1);

        enviar(
                        post(carro),
                        "{\"tipo\":\"DEVOLUCION\",\"tipoProducto\":\"B\",\"cantidad\":3,\"ubicacionId\":" + ubicacion
                                + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resumen[3].tipoProducto").value("B"))
                .andExpect(jsonPath("$.resumen[3].vendido").value(9));
        mvc.perform(get("/api/ubicaciones").header("Authorization", token))
                .andExpect(jsonPath("$[?(@.id == " + ubicacion + ")].stockB").value(11));

        // No se devuelve más de lo que queda en el carro; media canasta no va al carro
        enviar(post(carro), "{\"tipo\":\"DEVOLUCION\",\"tipoProducto\":\"B\",\"cantidad\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").isNotEmpty());
        enviar(post(carro), "{\"tipo\":\"CARGA\",\"tipoProducto\":\"AA_MEDIA\",\"cantidad\":1}")
                .andExpect(status().isBadRequest());
        enviar(post("/api/ruta/carro?fecha=2000-01-01"), "{\"tipo\":\"CARGA\",\"tipoProducto\":\"B\",\"cantidad\":1}")
                .andExpect(status().isConflict());

        // Anular la carga con devoluciones pendientes no se deja; anulando ambas todo vuelve a su sitio
        JsonNode movs = leer(carro).get("movimientos");
        long idCarga = movs.get(antes).get("id").asLong();
        long idDevolucion = movs.get(antes + 1).get("id").asLong();
        mvc.perform(delete("/api/ruta/carro/" + idCarga).header("Authorization", token))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/ruta/carro/" + idDevolucion).header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/ruta/carro/" + idCarga).header("Authorization", token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/ubicaciones").header("Authorization", token))
                .andExpect(jsonPath("$[?(@.id == " + ubicacion + ")].stockB").value(20));
    }

    @Autowired
    private com.distribuidora.huevos.domain.repositories.MovimientoCarroRepository carroRepository;

    @Test
    void loCargadoParaMananaEmpiezaElCarroDelDiaSiguiente() throws Exception {
        // Un día viejo (fuera de cualquier jornada de otros tests): carga para mañana y sobrante
        java.time.LocalDate dia = java.time.LocalDate.of(2001, 3, 10);
        carroRepository.save(new com.distribuidora.huevos.domain.entities.MovimientoCarro(
                null,
                dia,
                com.distribuidora.huevos.domain.enums.TipoMovimientoCarro.CARGA,
                null,
                com.distribuidora.huevos.domain.enums.TipoProducto.A,
                25,
                true,
                java.time.LocalDateTime.now()));

        JsonNode siguiente = leer("/api/ruta/carro?fecha=2001-03-11");
        JsonNode a = siguiente.get("resumen").get(2);
        assertThat(a.get("tipoProducto").asText()).isEqualTo("A");
        assertThat(a.get("deAyer").asInt()).isEqualTo(25);
        assertThat(a.get("vendido").asInt()).isEqualTo(25);
        assertThat(leer("/api/ruta/carro?fecha=" + dia)
                        .get("resumen")
                        .get(2)
                        .get("paraManana")
                        .asInt())
                .isEqualTo(25);
    }

    @Test
    void elHuevoQuePasaLaNocheEnElCarroCuentaEnElInventario() throws Exception {
        String fecha = leer("/api/jornadas/activa").get("fecha").asText();
        long ubicacion = json.readTree(enviar(post("/api/ubicaciones"), "{\"nombre\":\"Bodega Carro Manana\"}")
                        .andReturn()
                        .getResponse()
                        .getContentAsString())
                .get("id")
                .asLong();
        enviar(
                        post("/api/ubicaciones/" + ubicacion + "/movimientos"),
                        "{\"tipo\":\"ENTRADA\",\"tipoProducto\":\"EXTRA\",\"cantidad\":9,\"conBodega\":false}")
                .andExpect(status().isCreated());
        JsonNode antes =
                leer("/api/liquidacion/inventario?fecha=" + fecha).get("lineas").get(0);

        enviar(
                        post("/api/ruta/carro?fecha=" + fecha),
                        "{\"tipo\":\"CARGA\",\"tipoProducto\":\"EXTRA\",\"cantidad\":6,\"ubicacionId\":" + ubicacion
                                + ",\"paraSiguiente\":true}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resumen[0].paraManana")
                        .value(antes.get("enCarro").asInt() + 6));

        // Sale de la ubicación (−6) y entra al carro (+6): otras ubicaciones no cambia, el carro sí
        JsonNode despues =
                leer("/api/liquidacion/inventario?fecha=" + fecha).get("lineas").get(0);
        assertThat(despues.get("ubicaciones").asInt())
                .isEqualTo(antes.get("ubicaciones").asInt());
        assertThat(despues.get("enCarro").asInt())
                .isEqualTo(antes.get("enCarro").asInt() + 6);
    }
}
