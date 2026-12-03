package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.FiadoBarrio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class CierreRutaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 1);

    private static Dinero pesos(long v) {
        return Dinero.de(BigDecimal.valueOf(v));
    }

    @Test
    void sumaLosFiadosDeTodosLosBarrios() {
        CierreRuta cierre = CierreRuta.crear(
                null,
                HOY,
                List.of(
                        new FiadoBarrio(1L, "Norte", pesos(1_200_000)),
                        new FiadoBarrio(2L, "Sur", pesos(800_000)),
                        new FiadoBarrio(3L, "Centro", pesos(450_500))),
                pesos(3_500_000),
                pesos(400_000),
                pesos(50_000));

        assertThat(cierre.totalFiados()).isEqualTo(pesos(2_450_500));
        assertThat(cierre.getEfectivo()).isEqualTo(pesos(3_500_000));
        assertThat(cierre.getGuardadoEn()).isNotNull();
    }

    @Test
    void sinBarriosLosFiadosSonCero() {
        CierreRuta cierre = CierreRuta.crear(null, HOY, List.of(), pesos(0), pesos(0), pesos(0));
        assertThat(cierre.totalFiados()).isEqualTo(Dinero.cero());
    }

    @Test
    void rechazaBarriosRepetidosYMontosNegativos() {
        List<FiadoBarrio> repetidos =
                List.of(new FiadoBarrio(1L, "Norte", pesos(10)), new FiadoBarrio(1L, "Norte", pesos(20)));
        assertThatThrownBy(() -> CierreRuta.crear(null, HOY, repetidos, pesos(0), pesos(0), pesos(0)))
                .isInstanceOf(VentaOperacionException.class);

        List<FiadoBarrio> negativo = List.of(new FiadoBarrio(1L, "Norte", pesos(-1)));
        assertThatThrownBy(() -> CierreRuta.crear(null, HOY, negativo, pesos(0), pesos(0), pesos(0)))
                .isInstanceOf(PrecioInvalidoException.class)
                .hasMessageContaining("Norte");

        assertThatThrownBy(() -> CierreRuta.crear(null, HOY, List.of(), pesos(0), pesos(0), pesos(-5)))
                .isInstanceOf(PrecioInvalidoException.class)
                .hasMessageContaining("reguero");
    }

    @Test
    void elBarrioSeDesactivaYSeRenombraConNombreValido() {
        BarrioRuta barrio = BarrioRuta.nuevo("  Norte  ");
        assertThat(barrio.getNombre()).isEqualTo("Norte");
        assertThat(barrio.isActivo()).isTrue();
        barrio.desactivar();
        assertThat(barrio.isActivo()).isFalse();
        assertThatThrownBy(() -> barrio.renombrar(" ")).isInstanceOf(VentaOperacionException.class);
    }
}
