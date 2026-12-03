package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ProveedorTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 1);

    private static Dinero pesos(String v) {
        return Dinero.de(new BigDecimal(v));
    }

    @Test
    void cargoSubeYPagoBajaLaDeuda() {
        Proveedor p = Proveedor.nuevo(" Granja Uno ", null);
        p.aplicar(MovimientoProveedor.cargo(1L, HOY, pesos("12000000"), "Carro de huevo"));
        MovimientoProveedor pago = MovimientoProveedor.pago(1L, HOY, pesos("5000000"), true, null);
        p.aplicar(pago);

        assertThat(p.getNombre()).isEqualTo("Granja Uno");
        assertThat(p.getSaldo().getValor()).isEqualByComparingTo("7000000");
        assertThat(pago.isDesdeBanco()).isTrue();
    }

    @Test
    void noSePagaMasDeLoQueSeDebe() {
        Proveedor p = Proveedor.nuevo("Granja Uno", null);
        p.aplicar(MovimientoProveedor.saldoInicial(1L, HOY, pesos("1000")));

        assertThatThrownBy(() -> p.aplicar(MovimientoProveedor.pago(1L, HOY, pesos("1001"), false, null)))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void anularUnCargoYaPagadoExigeAnularAntesElPago() {
        Proveedor p = Proveedor.nuevo("Granja Uno", null);
        MovimientoProveedor cargo = MovimientoProveedor.cargo(1L, HOY, pesos("1000"), null);
        MovimientoProveedor pago = MovimientoProveedor.pago(1L, HOY, pesos("600"), true, null);
        p.aplicar(cargo);
        p.aplicar(pago);

        assertThatThrownBy(() -> p.revertir(cargo)).isInstanceOf(OperacionNoPermitidaException.class);

        p.revertir(pago);
        p.revertir(cargo);
        assertThat(p.getSaldo().getValor()).isEqualByComparingTo("0");
    }

    @Test
    void soloSeDesactivaSinDeudaYDesactivadoNoAdmiteMovimientos() {
        Proveedor p = Proveedor.nuevo("Granja Uno", null);
        p.aplicar(MovimientoProveedor.cargo(1L, HOY, pesos("10"), null));
        assertThatThrownBy(p::desactivar).isInstanceOf(OperacionNoPermitidaException.class);

        p.aplicar(MovimientoProveedor.pago(1L, HOY, pesos("10"), false, null));
        p.desactivar();
        assertThatThrownBy(() -> p.aplicar(MovimientoProveedor.cargo(1L, HOY, pesos("1"), null)))
                .isInstanceOf(OperacionNoPermitidaException.class);
        p.activar();
        assertThat(p.isActivo()).isTrue();
    }

    @Test
    void validaciones() {
        assertThatThrownBy(() -> Proveedor.nuevo("", null)).isInstanceOf(VentaOperacionException.class);
        assertThatThrownBy(() -> MovimientoProveedor.cargo(1L, HOY, pesos("0"), null))
                .isInstanceOf(CantidadInvalidaException.class);
        assertThat(MovimientoProveedor.cargo(1L, HOY, pesos("5"), "  ").getDescripcion())
                .isNull();
    }
}
