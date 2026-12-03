package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.enums.TipoMovimientoUbicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.StockInsuficienteException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class UbicacionTest {

    @Test
    void entraYSaleHuevoPorTipo() {
        Ubicacion casa = Ubicacion.nueva(" Casa ");
        casa.entrar(TipoProducto.AA, new Cantidad(20));
        casa.entrar(TipoProducto.B, new Cantidad(5));
        casa.sacar(TipoProducto.AA, new Cantidad(8));

        assertThat(casa.getNombre()).isEqualTo("Casa");
        assertThat(casa.stock(TipoProducto.AA)).isEqualTo(12);
        assertThat(casa.total()).isEqualTo(17);
    }

    @Test
    void noSacaMasDeLoQueHay() {
        Ubicacion casa = Ubicacion.nueva("Casa");
        casa.entrar(TipoProducto.EXTRA, new Cantidad(3));

        assertThatThrownBy(() -> casa.sacar(TipoProducto.EXTRA, new Cantidad(4)))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessageContaining("Casa");
    }

    @Test
    void soloSeDesactivaVaciaYDesactivadaNoAdmiteMovimientos() {
        Ubicacion mini = Ubicacion.nueva("Minibodega");
        mini.entrar(TipoProducto.A, new Cantidad(1));
        assertThatThrownBy(mini::desactivar).isInstanceOf(OperacionNoPermitidaException.class);

        mini.sacar(TipoProducto.A, new Cantidad(1));
        mini.desactivar();
        assertThatThrownBy(() -> mini.entrar(TipoProducto.A, new Cantidad(1)))
                .isInstanceOf(OperacionNoPermitidaException.class);
        mini.activar();
        assertThat(mini.isActiva()).isTrue();
    }

    @Test
    void soloCanastasEnterasDeLosCuatroTipos() {
        Ubicacion casa = Ubicacion.nueva("Casa");
        assertThatThrownBy(() -> casa.entrar(TipoProducto.AA_MEDIA, new Cantidad(1)))
                .isInstanceOf(VentaOperacionException.class);
        assertThatThrownBy(() -> MovimientoUbicacion.nuevo(
                        1L,
                        LocalDate.now(),
                        TipoMovimientoUbicacion.ENTRADA,
                        TipoProducto.EXTRA_MEDIA,
                        new Cantidad(1),
                        false,
                        null))
                .isInstanceOf(VentaOperacionException.class);
        assertThatThrownBy(() -> Ubicacion.nueva(" ")).isInstanceOf(VentaOperacionException.class);
    }
}
