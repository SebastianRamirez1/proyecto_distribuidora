package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.*;

import com.distribuidora.huevos.domain.enums.TipoCliente;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.Precio;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class VentaTest {

    private final Cliente clienteNormal = new Cliente(1L, "Juan", TipoCliente.NORMAL, null, null);

    @Test
    void calcularTotalMultiplicaCantidadPorPrecioUnitario() {
        Venta venta = new Venta(
                1L,
                clienteNormal,
                TipoProducto.EXTRA,
                new Cantidad(3),
                Precio.de("4.00"),
                Precio.cero(),
                TipoPago.EFECTIVO,
                LocalDateTime.now());

        Dinero total = venta.calcularTotal();
        assertThat(total.getValor()).isEqualByComparingTo("12.00");
    }

    @Test
    void calcularTotalParaUnaCanasta() {
        Venta venta = new Venta(
                1L,
                clienteNormal,
                TipoProducto.A,
                new Cantidad(1),
                Precio.de("3.00"),
                Precio.cero(),
                TipoPago.TRANSFERENCIA,
                LocalDateTime.now());

        Dinero total = venta.calcularTotal();
        assertThat(total.getValor()).isEqualByComparingTo("3.00");
    }

    @Test
    void ventaNoExponeSetters() {
        Venta venta = new Venta(
                1L,
                clienteNormal,
                TipoProducto.EXTRA,
                new Cantidad(2),
                Precio.de("4.50"),
                Precio.cero(),
                TipoPago.FIADO,
                LocalDateTime.now());

        assertThat(venta.getId()).isEqualTo(1L);
        assertThat(venta.getCantidad().getValor()).isEqualTo(2);
        assertThat(venta.getPrecioUnitario().getValor()).isEqualByComparingTo("4.50");
    }

    @Test
    void ventaConClienteNuloEsValida() {
        // cliente null = venta al público general (sin registro en BD)
        Venta venta = new Venta(
                1L,
                null,
                TipoProducto.EXTRA,
                new Cantidad(1),
                Precio.de("4.00"),
                Precio.cero(),
                TipoPago.EFECTIVO,
                LocalDateTime.now());

        assertThat(venta.getCliente()).isNull();
        assertThat(venta.calcularTotal().getValor()).isEqualByComparingTo("4.00");
    }
}
