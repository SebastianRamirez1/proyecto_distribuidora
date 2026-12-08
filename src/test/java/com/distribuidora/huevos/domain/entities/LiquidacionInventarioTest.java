package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.ExcepcionPrecio;
import com.distribuidora.huevos.domain.valueobjects.LineaLiquidacion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class LiquidacionInventarioTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 1);

    private static Dinero pesos(long v) {
        return Dinero.de(BigDecimal.valueOf(v));
    }

    private static List<LineaLiquidacion> lineas(LineaLiquidacion extra) {
        return List.of(
                extra,
                new LineaLiquidacion(TipoProducto.AA, 100, null, 20, pesos(15000)),
                new LineaLiquidacion(TipoProducto.A, 0, null, 0, pesos(14000)),
                new LineaLiquidacion(TipoProducto.B, 10.0, 9.0, 0, pesos(12000)));
    }

    @Test
    void excepcionesASuPrecioYElRestoAlPrecioNormal() {
        // 640 contadas en bodega + 3 en otras ubicaciones = 643; 19 de otra carga a 16.000
        LineaLiquidacion extra = new LineaLiquidacion(TipoProducto.EXTRA, 645, 640.0, 3, pesos(16500));
        LiquidacionInventario liq = LiquidacionInventario.crear(
                null, HOY, lineas(extra), List.of(new ExcepcionPrecio(TipoProducto.EXTRA, 19, pesos(16000))));

        assertThat(liq.linea(TipoProducto.EXTRA).canastas()).isEqualTo(643);
        assertThat(liq.linea(TipoProducto.EXTRA).diferencia()).isEqualTo(-5);
        // 624 × 16.500 + 19 × 16.000
        assertThat(liq.valor(TipoProducto.EXTRA).getValor()).isEqualByComparingTo("10600000");
        // Sin conteo se usa el sistema: (100 + 20) × 15.000
        assertThat(liq.valor(TipoProducto.AA).getValor()).isEqualByComparingTo("1800000");
        assertThat(liq.linea(TipoProducto.AA).diferencia()).isNull();
        // B contado 9 × 12.000
        assertThat(liq.valor(TipoProducto.B).getValor()).isEqualByComparingTo("108000");
        assertThat(liq.total().getValor()).isEqualByComparingTo("12508000");
    }

    @Test
    void mismoStockComparaAppYOtrasUbicacionesPeroNoElConteo() {
        LiquidacionInventario guardada = new LiquidacionInventario(
                1L, HOY, lineas(new LineaLiquidacion(TipoProducto.EXTRA, 10, 9.0, 0, pesos(16500))), List.of(), null);
        LiquidacionInventario otroConteo = new LiquidacionInventario(
                1L, HOY, lineas(new LineaLiquidacion(TipoProducto.EXTRA, 10, 8.0, 0, pesos(16500))), List.of(), null);
        LiquidacionInventario trasladado = new LiquidacionInventario(
                1L, HOY, lineas(new LineaLiquidacion(TipoProducto.EXTRA, 10, 9.0, 5, pesos(16500))), List.of(), null);

        assertThat(guardada.mismoStock(otroConteo)).isTrue();
        assertThat(guardada.mismoStock(trasladado)).isFalse();
    }

    @Test
    void mediasCanastasSeValoranPorMitad() {
        LineaLiquidacion extra = new LineaLiquidacion(TipoProducto.EXTRA, 10.5, null, 0, pesos(16000));
        LiquidacionInventario liq = LiquidacionInventario.crear(null, HOY, lineas(extra), List.of());

        assertThat(liq.valor(TipoProducto.EXTRA).getValor()).isEqualByComparingTo("168000");
    }

    @Test
    void noHayMasCanastasEspecialesQueCanastas() {
        LineaLiquidacion extra = new LineaLiquidacion(TipoProducto.EXTRA, 10, null, 0, pesos(16500));

        assertThatThrownBy(() -> LiquidacionInventario.crear(
                        null, HOY, lineas(extra), List.of(new ExcepcionPrecio(TipoProducto.EXTRA, 11, pesos(1)))))
                .isInstanceOf(CantidadInvalidaException.class)
                .hasMessageContaining("EXTRA");
    }

    @Test
    void validaLineas() {
        LineaLiquidacion extra = new LineaLiquidacion(TipoProducto.EXTRA, 10, null, 0, pesos(1));
        // Falta un tipo
        assertThatThrownBy(() ->
                        LiquidacionInventario.crear(null, HOY, lineas(extra).subList(0, 3), List.of()))
                .isInstanceOf(CantidadInvalidaException.class);
        // Conteo que no es canasta ni media
        LineaLiquidacion rara = new LineaLiquidacion(TipoProducto.EXTRA, 10, 3.3, 0, pesos(1));
        assertThatThrownBy(() -> LiquidacionInventario.crear(null, HOY, lineas(rara), List.of()))
                .isInstanceOf(CantidadInvalidaException.class);
        // Precio negativo
        LineaLiquidacion negativa = new LineaLiquidacion(TipoProducto.EXTRA, 10, null, 0, pesos(-1));
        assertThatThrownBy(() -> LiquidacionInventario.crear(null, HOY, lineas(negativa), List.of()))
                .isInstanceOf(PrecioInvalidoException.class);
    }
}
