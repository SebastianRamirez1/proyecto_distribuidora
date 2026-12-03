package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MayoristaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 1);

    private static Dinero pesos(String v) {
        return Dinero.de(new BigDecimal(v));
    }

    @Test
    void ventaCalculaMontoYSubeElSaldo() {
        Mayorista m = Mayorista.nuevo("  Mayorista Uno ", null);
        MovimientoMayorista venta =
                MovimientoMayorista.venta(1L, HOY, TipoProducto.AA, new Cantidad(100), pesos("15800"));

        m.aplicar(venta);

        assertThat(m.getNombre()).isEqualTo("Mayorista Uno");
        assertThat(venta.getMonto().getValor()).isEqualByComparingTo("1580000");
        assertThat(m.getSaldo().getValor()).isEqualByComparingTo("1580000");
    }

    @Test
    void abonoBajaElSaldoYPuedeDejarSaldoAFavor() {
        Mayorista m = Mayorista.nuevo("Mayorista Uno", null);
        m.aplicar(MovimientoMayorista.saldoInicial(1L, HOY, pesos("100000")));
        m.aplicar(MovimientoMayorista.abono(1L, HOY, pesos("150000"), TipoPago.TRANSFERENCIA, null));

        assertThat(m.getSaldo().getValor()).isEqualByComparingTo("-50000");
    }

    @Test
    void revertirDeshaceElMovimiento() {
        Mayorista m = Mayorista.nuevo("Mayorista Uno", null);
        MovimientoMayorista abono = MovimientoMayorista.abono(1L, HOY, pesos("30000"), TipoPago.EFECTIVO, null);
        m.aplicar(MovimientoMayorista.saldoInicial(1L, HOY, pesos("100000")));
        m.aplicar(abono);

        m.revertir(abono);

        assertThat(m.getSaldo().getValor()).isEqualByComparingTo("100000");
    }

    @Test
    void soloSeDesactivaConSaldoEnCeroYDesactivadoNoAdmiteMovimientos() {
        Mayorista m = Mayorista.nuevo("Mayorista Uno", null);
        m.aplicar(MovimientoMayorista.saldoInicial(1L, HOY, pesos("1000")));
        assertThatThrownBy(m::desactivar).isInstanceOf(OperacionNoPermitidaException.class);

        m.aplicar(MovimientoMayorista.abono(1L, HOY, pesos("1000"), TipoPago.EFECTIVO, null));
        m.desactivar();

        assertThat(m.isActivo()).isFalse();
        assertThatThrownBy(() -> m.aplicar(MovimientoMayorista.saldoInicial(1L, HOY, pesos("1"))))
                .isInstanceOf(OperacionNoPermitidaException.class);
        m.activar();
        assertThat(m.isActivo()).isTrue();
    }

    @Test
    void validaciones() {
        assertThatThrownBy(() -> Mayorista.nuevo(" ", null)).isInstanceOf(VentaOperacionException.class);
        assertThatThrownBy(
                        () -> MovimientoMayorista.venta(1L, HOY, TipoProducto.EXTRA_MEDIA, new Cantidad(1), pesos("1")))
                .isInstanceOf(VentaOperacionException.class);
        assertThatThrownBy(() -> MovimientoMayorista.venta(1L, HOY, TipoProducto.AA, new Cantidad(1), pesos("0")))
                .isInstanceOf(PrecioInvalidoException.class);
        assertThatThrownBy(() -> MovimientoMayorista.abono(1L, HOY, pesos("10"), TipoPago.FIADO, null))
                .isInstanceOf(VentaOperacionException.class);
        assertThatThrownBy(() -> MovimientoMayorista.abono(1L, HOY, pesos("0"), TipoPago.EFECTIVO, null))
                .isInstanceOf(CantidadInvalidaException.class);
        assertThatThrownBy(() -> MovimientoMayorista.saldoInicial(1L, HOY, pesos("-5")))
                .isInstanceOf(CantidadInvalidaException.class);
    }
}
