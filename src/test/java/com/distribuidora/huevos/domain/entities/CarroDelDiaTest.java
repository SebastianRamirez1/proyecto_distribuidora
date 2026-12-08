package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.enums.TipoMovimientoCarro;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CarroDelDiaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 7);

    private static MovimientoCarro mov(TipoMovimientoCarro tipo, TipoProducto producto, int cantidad) {
        return MovimientoCarro.nuevo(HOY, tipo, null, producto, new Cantidad(cantidad), false);
    }

    @Test
    void vendidoEsLoCargadoMenosLoDevueltoPorTipo() {
        CarroDelDia carro = new CarroDelDia(List.of(
                mov(TipoMovimientoCarro.CARGA, TipoProducto.AA, 30),
                mov(TipoMovimientoCarro.CARGA, TipoProducto.AA, 10),
                mov(TipoMovimientoCarro.DEVOLUCION, TipoProducto.AA, 6),
                mov(TipoMovimientoCarro.CARGA, TipoProducto.B, 5)));

        assertThat(carro.cargado(TipoProducto.AA)).isEqualTo(40);
        assertThat(carro.devuelto(TipoProducto.AA)).isEqualTo(6);
        assertThat(carro.vendido(TipoProducto.AA)).isEqualTo(34);
        assertThat(carro.vendido(TipoProducto.B)).isEqualTo(5);
        assertThat(carro.vendido(TipoProducto.EXTRA)).isZero();
    }

    @Test
    void noSeDevuelveMasDeLoQueQuedaEnElCarro() {
        CarroDelDia carro = new CarroDelDia(List.of(
                mov(TipoMovimientoCarro.CARGA, TipoProducto.A, 10),
                mov(TipoMovimientoCarro.DEVOLUCION, TipoProducto.A, 4)));

        carro.validarDevolucion(TipoProducto.A, 6);
        assertThatThrownBy(() -> carro.validarDevolucion(TipoProducto.A, 7))
                .isInstanceOf(VentaOperacionException.class)
                .hasMessageContaining("se cargaron 10 y ya se devolvieron 4");
        assertThatThrownBy(() -> carro.validarDevolucion(TipoProducto.EXTRA, 1))
                .isInstanceOf(VentaOperacionException.class);
    }

    @Test
    void anularUnaCargaNoPuedeDejarMasDevueltoQueCargado() {
        MovimientoCarro carga = mov(TipoMovimientoCarro.CARGA, TipoProducto.AA, 10);
        MovimientoCarro devolucion = mov(TipoMovimientoCarro.DEVOLUCION, TipoProducto.AA, 3);
        CarroDelDia carro = new CarroDelDia(List.of(carga, devolucion));

        assertThatThrownBy(() -> carro.validarAnulacion(carga)).isInstanceOf(OperacionNoPermitidaException.class);
        carro.validarAnulacion(devolucion);
    }

    private static MovimientoCarro paraManana(TipoMovimientoCarro tipo, TipoProducto producto, int cantidad) {
        return MovimientoCarro.nuevo(HOY, tipo, null, producto, new Cantidad(cantidad), true);
    }

    @Test
    void elCarroEmpiezaConLoQueSeCargoAyerParaHoy() {
        // Ayer se cargaron 50 AA para hoy y quedaron 5 de sobrante en el carro
        List<MovimientoCarro> ayer = List.of(
                paraManana(TipoMovimientoCarro.CARGA, TipoProducto.AA, 50),
                paraManana(TipoMovimientoCarro.DEVOLUCION, TipoProducto.AA, 5));
        CarroDelDia carro = new CarroDelDia(
                ayer,
                List.of(
                        mov(TipoMovimientoCarro.CARGA, TipoProducto.AA, 10),
                        mov(TipoMovimientoCarro.DEVOLUCION, TipoProducto.AA, 8),
                        paraManana(TipoMovimientoCarro.DEVOLUCION, TipoProducto.AA, 2),
                        paraManana(TipoMovimientoCarro.CARGA, TipoProducto.AA, 40)));

        assertThat(carro.deAyer(TipoProducto.AA)).isEqualTo(55);
        assertThat(carro.cargado(TipoProducto.AA)).isEqualTo(65);
        // El sobrante que se queda cuenta como devuelto hoy
        assertThat(carro.devuelto(TipoProducto.AA)).isEqualTo(10);
        assertThat(carro.vendido(TipoProducto.AA)).isEqualTo(55);
        // Pasan la noche en el carro: 40 cargadas para mañana + 2 de sobrante
        assertThat(carro.paraManana(TipoProducto.AA)).isEqualTo(42);
    }

    @Test
    void elSobranteQueSeQuedaNoVaAUnaBodega() {
        assertThatThrownBy(() -> MovimientoCarro.nuevo(
                        HOY, TipoMovimientoCarro.DEVOLUCION, 7L, TipoProducto.AA, new Cantidad(1), true))
                .isInstanceOf(VentaOperacionException.class);
    }

    @Test
    void soloCanastasEnterasDeLosCuatroTipos() {
        assertThatThrownBy(() -> mov(TipoMovimientoCarro.CARGA, TipoProducto.AA_MEDIA, 1))
                .isInstanceOf(VentaOperacionException.class);
        assertThatThrownBy(() -> mov(null, TipoProducto.AA, 1)).isInstanceOf(VentaOperacionException.class);
    }
}
