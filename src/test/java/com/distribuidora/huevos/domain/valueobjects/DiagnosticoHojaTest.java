package com.distribuidora.huevos.domain.valueobjects;

import static org.assertj.core.api.Assertions.assertThat;

import com.distribuidora.huevos.domain.entities.EntradaInventario;
import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja.Datos;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja.Donde;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja.Hallazgo;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja.Registro;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja.Tipo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DiagnosticoHojaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 11);

    private static Dinero pesos(long v) {
        return Dinero.de(BigDecimal.valueOf(v));
    }

    /** Conteo ficticio: faltan 10 A; lo demás cuadra. */
    private static LiquidacionInventario inventario() {
        return new LiquidacionInventario(
                1L,
                HOY,
                List.of(
                        new LineaLiquidacion(TipoProducto.EXTRA, 196, 196.0, 280, pesos(16_500)),
                        new LineaLiquidacion(TipoProducto.AA, 230, 230.0, 390, pesos(15_300)),
                        new LineaLiquidacion(TipoProducto.A, 80, 70.0, 120, pesos(15_000)),
                        new LineaLiquidacion(TipoProducto.B, 20, null, 0, pesos(14_500))),
                List.of(),
                null);
    }

    private static EntradaInventario entrada(TipoProducto tipo, int cantidad) {
        return EntradaInventario.nueva(HOY, tipo, cantidad);
    }

    private static List<Hallazgo> diagnosticar(
            Long sinExplicar, List<EntradaInventario> entradas, long cargos, List<Registro> registros, Long banco) {
        return DiagnosticoHoja.diagnosticar(new Datos(
                        sinExplicar == null ? null : pesos(sinExplicar),
                        inventario(),
                        entradas,
                        pesos(cargos),
                        registros,
                        banco == null ? null : pesos(banco)))
                .hallazgos();
    }

    @Test
    void huevoQueEntroSinDeudaEsLoPrimeroQueSenala() {
        // Carro de 200 EXTRA + 300 AA, sin deuda nueva: 3.300.000 + 4.590.000 = 7.890.000
        List<Hallazgo> h = diagnosticar(
                7_740_000L, List.of(entrada(TipoProducto.EXTRA, 200), entrada(TipoProducto.AA, 300)), 0, List.of(), 0L);

        assertThat(h).extracting(Hallazgo::tipo).containsExactly(Tipo.HUEVO_SIN_DEUDA, Tipo.CONTEO);
        Hallazgo huevo = h.get(0);
        assertThat(huevo.donde()).isEqualTo(Donde.PROVEEDORES);
        assertThat(huevo.monto().getValor()).isEqualByComparingTo("7890000");
        assertThat(huevo.mensaje()).contains("500 canastas", "EXTRA 200", "AA 300", "$ 7.890.000");
        assertThat(huevo.accion()).contains("Deuda nueva");
        // Faltan 10 A: −150.000
        assertThat(h.get(1).monto().getValor()).isEqualByComparingTo("-150000");
        assertThat(h.get(1).mensaje()).contains("faltan 10 canastas A");
    }

    @Test
    void conDeudaRegistradaSoloAvisaSiElValorNoCoincide() {
        List<EntradaInventario> carro = List.of(entrada(TipoProducto.EXTRA, 200));
        // 200 × 16.500 = 3.300.000; la factura fue de 3.000.000 → la hoja gana 300.000
        assertThat(diagnosticar(150_000L, carro, 3_000_000, List.of(), 0L))
                .filteredOn(x -> x.tipo() == Tipo.PRECIO_HUEVO_NUEVO)
                .singleElement()
                .satisfies(x -> {
                    assertThat(x.monto().getValor()).isEqualByComparingTo("300000");
                    assertThat(x.mensaje()).contains("$ 3.300.000", "$ 3.000.000");
                });
        // Dentro de la tolerancia no dice nada
        assertThat(diagnosticar(0L, carro, 3_280_000, List.of(), 0L))
                .extracting(Hallazgo::tipo)
                .doesNotContain(Tipo.PRECIO_HUEVO_NUEVO, Tipo.HUEVO_SIN_DEUDA);
    }

    @Test
    void deudaNuevaSinHuevoCargado() {
        assertThat(diagnosticar(-2_000_000L, List.of(), 2_000_000, List.of(), 0L))
                .filteredOn(x -> x.tipo() == Tipo.DEUDA_SIN_HUEVO)
                .singleElement()
                .satisfies(x -> {
                    assertThat(x.donde()).isEqualTo(Donde.INVENTARIO);
                    assertThat(x.monto().getValor()).isEqualByComparingTo("-2000000");
                });
    }

    @Test
    void unPagoRegistradoDosVecesCoincideConLoQueSobra() {
        Registro pago = new Registro("el pago desde el banco a Granja", pesos(1_200_000), 1, Donde.PROVEEDORES);
        List<Hallazgo> h = diagnosticar(1_199_500L, List.of(), 0, List.of(pago, pago), 0L);
        assertThat(h)
                .filteredOn(x -> x.tipo() == Tipo.COINCIDE_REGISTRO)
                .hasSize(2)
                .allSatisfy(x -> {
                    assertThat(x.mensaje()).contains("registrado 2 veces");
                    assertThat(x.accion()).contains("anula uno");
                });
    }

    @Test
    void unaDeudaQueFaltaRegistrarApareceAlReves() {
        Registro cargo = new Registro("la deuda nueva con Granja", pesos(5_000_000), -1, Donde.PROVEEDORES);
        // La deuda sube lo explicado: si sobra +5.000.000 sin explicar, falta otra igual
        assertThat(diagnosticar(5_000_000L, List.of(), 0, List.of(cargo), 0L))
                .filteredOn(x -> x.tipo() == Tipo.COINCIDE_REGISTRO)
                .singleElement()
                .satisfies(x -> assertThat(x.mensaje()).contains("al revés"));
    }

    @Test
    void detectaUnCeroDeMasYUnoQueFalta() {
        Registro gasto = new Registro("el gasto «arreglo del carro»", pesos(800_000), 1, Donde.GASTOS);
        // Se escribió 800.000 y era 80.000: el gasto bajó de más lo esperado → sobran 720.000
        assertThat(diagnosticar(720_000L, List.of(), 0, List.of(gasto), 0L))
                .filteredOn(x -> x.tipo() == Tipo.CERO_DE_MAS)
                .singleElement()
                .satisfies(x -> {
                    assertThat(x.mensaje())
                            .contains("¿El gasto «arreglo del carro» de $ 800.000 tiene un cero de más?");
                    assertThat(x.accion()).contains("$ 80.000");
                    assertThat(x.donde()).isEqualTo(Donde.GASTOS);
                });

        Registro menuda = new Registro("la menuda contada (C)", pesos(25_000), 1, Donde.MENUDA);
        // Se escribió 25.000 y eran 250.000: faltan 225.000
        assertThat(diagnosticar(-225_000L, List.of(), 0, List.of(menuda), 0L))
                .filteredOn(x -> x.tipo() == Tipo.CERO_DE_MAS)
                .singleElement()
                .satisfies(x -> assertThat(x.accion()).contains("$ 250.000"));
    }

    @Test
    void sinDescuadreNoBuscaCoincidenciasYUnGastoChicoNoCoincideConCualquierCosa() {
        Registro gasto = new Registro("el gasto «almuerzo»", pesos(30_000), 1, Donde.GASTOS);
        assertThat(diagnosticar(30_000L, List.of(), 0, List.of(gasto), 0L))
                .extracting(Hallazgo::tipo)
                .doesNotContain(Tipo.COINCIDE_REGISTRO);
        Registro otro = new Registro("el gasto «gasolina»", pesos(60_000), 1, Donde.GASTOS);
        assertThat(diagnosticar(100_000L, List.of(), 0, List.of(otro), 0L))
                .extracting(Hallazgo::tipo)
                .doesNotContain(Tipo.COINCIDE_REGISTRO, Tipo.CERO_DE_MAS);
    }

    @Test
    void bancoEnNegativoYSinHojaAnterior() {
        List<Hallazgo> h = diagnosticar(null, List.of(), 0, List.of(), -1_500_000L);
        assertThat(h).extracting(Hallazgo::tipo).containsExactly(Tipo.BANCO_NEGATIVO, Tipo.CONTEO);
        assertThat(h.get(0).mensaje()).contains("−$ 1.500.000");
    }
}
