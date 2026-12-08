package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;

import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class AbonoAutomaticoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 8);

    private static Dinero pesos(long v) {
        return Dinero.de(BigDecimal.valueOf(v));
    }

    private static Proveedor proveedor(long id, boolean activo, long deuda) {
        return new Proveedor(id, "Proveedor " + id, null, activo, pesos(deuda), LocalDateTime.now());
    }

    @Test
    void abonaPrimeroALosMasAntiguosHastaDondeAlcance() {
        List<MovimientoProveedor> abonos = MovimientoProveedor.abonosAutomaticos(
                HOY,
                pesos(7_000_000),
                List.of(proveedor(3, true, 4_000_000), proveedor(1, true, 5_000_000), proveedor(2, true, 0)));

        assertThat(abonos).hasSize(2);
        assertThat(abonos.get(0).getProveedorId()).isEqualTo(1L);
        assertThat(abonos.get(0).getMonto()).isEqualTo(pesos(5_000_000));
        assertThat(abonos.get(1).getProveedorId()).isEqualTo(3L);
        assertThat(abonos.get(1).getMonto()).isEqualTo(pesos(2_000_000));
        assertThat(abonos).allMatch(MovimientoProveedor::esAbonoAutomatico);
        assertThat(abonos).allMatch(MovimientoProveedor::isDesdeBanco);
    }

    @Test
    void conElBancoEnCeroOEnRojoNoAbona() {
        List<Proveedor> proveedores = List.of(proveedor(1, true, 5_000_000));
        assertThat(MovimientoProveedor.abonosAutomaticos(HOY, pesos(0), proveedores))
                .isEmpty();
        assertThat(MovimientoProveedor.abonosAutomaticos(HOY, pesos(-100), proveedores))
                .isEmpty();
    }

    @Test
    void noAbonaAProveedoresDesactivadosNiPagaDeMas() {
        List<MovimientoProveedor> abonos = MovimientoProveedor.abonosAutomaticos(
                HOY, pesos(10_000_000), List.of(proveedor(1, false, 5_000_000), proveedor(2, true, 300_000)));

        assertThat(abonos).hasSize(1);
        assertThat(abonos.get(0).getMonto()).isEqualTo(pesos(300_000));
    }

    @Test
    void unPagoManualConLaMismaPlataNoEsAutomaticoSiNoSaleDelBanco() {
        assertThat(MovimientoProveedor.pago(1L, HOY, pesos(1), false, MovimientoProveedor.ABONO_AUTOMATICO)
                        .esAbonoAutomatico())
                .isFalse();
    }
}
