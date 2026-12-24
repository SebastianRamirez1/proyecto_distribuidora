package com.distribuidora.huevos.domain.valueobjects;

import static org.assertj.core.api.Assertions.assertThat;

import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.entities.Merma;
import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.enums.MotivoCambio;
import com.distribuidora.huevos.domain.enums.MotivoMerma;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CuadreHojaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 8);

    private static Dinero pesos(long v) {
        return Dinero.de(BigDecimal.valueOf(v));
    }

    /** Inventario contado (ficticio): faltan 35 EXTRA y sobran 2 B. */
    private static LiquidacionInventario inventario() {
        return new LiquidacionInventario(
                1L,
                HOY,
                List.of(
                        new LineaLiquidacion(TipoProducto.EXTRA, 270, 235.0, 0, pesos(16_500)),
                        new LineaLiquidacion(TipoProducto.AA, 100, 100.0, 20, pesos(15_000)),
                        new LineaLiquidacion(TipoProducto.A, 0, null, 0, pesos(14_000)),
                        new LineaLiquidacion(TipoProducto.B, 10, 12.0, 0, pesos(12_000))),
                List.of(),
                null);
    }

    @Test
    void unRetiroDelDuenoYLosGastosExplicanLaBajada() {
        CuadreHoja cuadre =
                CuadreHoja.calcular(pesos(3_000_000), pesos(200_000), List.of(), List.of(), List.of(), null);

        assertThat(cuadre.explicado().get(MotivoCambio.RETIROS)).isEqualTo(pesos(-3_000_000));
        assertThat(cuadre.explicado().get(MotivoCambio.GASTOS)).isEqualTo(pesos(-200_000));
        assertThat(cuadre.esperado()).isEqualTo(pesos(-3_200_000));
        // El total bajó justo eso: no hay nada sin explicar
        assertThat(cuadre.sinExplicar(pesos(-3_200_000))).isEqualTo(pesos(0));
        assertThat(CuadreHoja.descuadre(cuadre.sinExplicar(pesos(-3_200_000)))).isFalse();
    }

    @Test
    void lasVentasAMayoristasSubenElTotalPorSuGanancia() {
        MovimientoMayorista venta =
                MovimientoMayorista.venta(1L, HOY, TipoProducto.AA, new Cantidad(100), pesos(15_800));
        MovimientoMayorista abono = MovimientoMayorista.abono(1L, HOY, pesos(500_000), TipoPago.EFECTIVO, null);

        CuadreHoja cuadre =
                CuadreHoja.calcular(pesos(0), pesos(0), List.of(venta, abono), List.of(), List.of(), inventario());

        // 100 × (15.800 − 15.000); el abono no cambia el total
        assertThat(cuadre.explicado().get(MotivoCambio.GANANCIA_MAYORISTAS)).isEqualTo(pesos(80_000));
        // Sin inventario guardado no hay precio de liquidación para calcularla
        assertThat(CuadreHoja.calcular(pesos(0), pesos(0), List.of(venta), List.of(), List.of(), null)
                        .explicado()
                        .get(MotivoCambio.GANANCIA_MAYORISTAS))
                .isEqualTo(pesos(0));
    }

    @Test
    void elHuevoFiadoSubeYLosAbonosDesdeElBancoBajanSinSerDescuadre() {
        List<MovimientoProveedor> proveedores = List.of(
                MovimientoProveedor.cargo(1L, HOY, pesos(20_000_000), "Carro de huevo"),
                MovimientoProveedor.pago(1L, HOY, pesos(5_000_000), true, null),
                // Pagado con otro dinero: no sale del banco de la hoja
                MovimientoProveedor.pago(1L, HOY, pesos(1_000_000), false, null));

        CuadreHoja cuadre = CuadreHoja.calcular(pesos(0), pesos(0), List.of(), proveedores, List.of(), null);

        assertThat(cuadre.explicado().get(MotivoCambio.CARGOS_PROVEEDORES)).isEqualTo(pesos(20_000_000));
        assertThat(cuadre.explicado().get(MotivoCambio.ABONOS_PROVEEDORES)).isEqualTo(pesos(-5_000_000));
        assertThat(cuadre.sinExplicar(pesos(15_000_000))).isEqualTo(pesos(0));
    }

    private static Merma merma(MotivoMerma motivo, TipoProducto tipo, int cantidad) {
        return Merma.nueva(HOY, tipo, new Cantidad(cantidad), motivo, null, null);
    }

    @Test
    void elHuevoDanadoExplicaLoQueBajoElInventarioYElRepuestoLoQueSubio() {
        List<Merma> danado = List.of(
                merma(MotivoMerma.ROTO, TipoProducto.EXTRA, 4),
                // 3 medias canastas = 1,5
                merma(MotivoMerma.PODRIDO, TipoProducto.AA_MEDIA, 3));
        assertThat(CuadreHoja.calcular(pesos(0), pesos(0), List.of(), List.of(), danado, inventario())
                        .explicado()
                        .get(MotivoCambio.MERMAS))
                // −4 × 16.500 − 1,5 × 15.000
                .isEqualTo(pesos(-88_500));

        List<Merma> repuesto = List.of(merma(MotivoMerma.REPUESTO, TipoProducto.EXTRA, 4));
        assertThat(CuadreHoja.calcular(pesos(0), pesos(0), List.of(), List.of(), repuesto, inventario())
                        .explicado()
                        .get(MotivoCambio.MERMAS))
                .isEqualTo(pesos(66_000));

        // Sin inventario guardado no hay precio de liquidación para valorarlo
        assertThat(CuadreHoja.calcular(pesos(0), pesos(0), List.of(), List.of(), danado, null)
                        .explicado()
                        .get(MotivoCambio.MERMAS))
                .isEqualTo(pesos(0));
    }

    @Test
    void soloAvisaCuandoLoSinExplicarPasaDeLaTolerancia() {
        CuadreHoja cuadre = CuadreHoja.calcular(pesos(0), pesos(0), List.of(), List.of(), List.of(), null);

        assertThat(CuadreHoja.descuadre(cuadre.sinExplicar(pesos(50_000)))).isFalse();
        assertThat(CuadreHoja.descuadre(cuadre.sinExplicar(pesos(-50_000)))).isFalse();
        // Un faltante de 80.000 ya se nota
        assertThat(CuadreHoja.descuadre(cuadre.sinExplicar(pesos(-80_000)))).isTrue();
        assertThat(CuadreHoja.descuadre(cuadre.sinExplicar(pesos(50_001)))).isTrue();
    }

    @Test
    void lasPistasSonLosTiposQueNoCoincidieronConLaApp() {
        CuadreHoja cuadre = CuadreHoja.calcular(pesos(0), pesos(0), List.of(), List.of(), List.of(), inventario());

        assertThat(cuadre.pistas())
                .containsExactly(
                        new CuadreHoja.Pista(TipoProducto.EXTRA, -35, pesos(-577_500)),
                        new CuadreHoja.Pista(TipoProducto.B, 2, pesos(24_000)));
    }
}
