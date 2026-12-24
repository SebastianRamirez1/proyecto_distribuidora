package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HojaLiquidacionTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 2);

    private static Dinero pesos(long v) {
        return Dinero.de(BigDecimal.valueOf(v));
    }

    /** Montos de ejemplo (ficticios) con la menuda incluida. */
    private static Map<ConceptoHoja, Dinero> montos() {
        Map<ConceptoHoja, Dinero> m = new EnumMap<>(ConceptoHoja.class);
        m.put(ConceptoHoja.FIADOS_BODEGA, pesos(20_000_000));
        m.put(ConceptoHoja.FIADOS_RUTA, pesos(30_000_000));
        m.put(ConceptoHoja.INVENTARIO, pesos(40_000_000));
        m.put(ConceptoHoja.MENUDA_CONTADA, pesos(1_500_000));
        m.put(ConceptoHoja.MENUDA_ESTIMADA, pesos(0));
        m.put(ConceptoHoja.REGUERO, pesos(300_000));
        m.put(ConceptoHoja.MAYORISTAS, pesos(10_000_000));
        m.put(ConceptoHoja.BANCO, pesos(50_000_000));
        return m;
    }

    @Test
    void elTotalSumaTodosLosBloques() {
        HojaLiquidacion hoja = HojaLiquidacion.crear(null, HOY, montos());
        // 20.000.000 + 30.000.000 + 40.000.000 + 1.500.000 + 300.000 + 10.000.000 + 50.000.000
        assertThat(hoja.total()).isEqualTo(pesos(151_800_000));
    }

    @Test
    void unBancoEnRojoRestaDelTotal() {
        Map<ConceptoHoja, Dinero> m = montos();
        m.put(ConceptoHoja.BANCO, pesos(-1_800_000));
        assertThat(HojaLiquidacion.crear(null, HOY, m).total()).isEqualTo(pesos(100_000_000));
    }

    @Test
    void lasMonedasEstimadasSumanAlTotal() {
        Map<ConceptoHoja, Dinero> m = montos();
        m.put(ConceptoHoja.MENUDA_ESTIMADA, pesos(200_000));
        assertThat(HojaLiquidacion.crear(null, HOY, m).total()).isEqualTo(pesos(152_000_000));
    }

    @Test
    void laMenudaSumaLosTresRenglonesQueSeEscriben() {
        Map<ConceptoHoja, Dinero> m = montos();
        m.put(ConceptoHoja.MENUDA_ESTIMADA, pesos(200_000));
        // C 1.500.000 + R 300.000 + tarro de monedas pequeñas 200.000
        assertThat(HojaLiquidacion.crear(null, HOY, m).menuda()).isEqualTo(pesos(2_000_000));
    }

    @Test
    void laMenudaEsObligatoriaYNoNegativa() {
        Map<ConceptoHoja, Dinero> sinMenuda = montos();
        sinMenuda.remove(ConceptoHoja.REGUERO);
        assertThatThrownBy(() -> HojaLiquidacion.crear(null, HOY, sinMenuda))
                .isInstanceOf(PrecioInvalidoException.class);

        Map<ConceptoHoja, Dinero> negativa = montos();
        negativa.put(ConceptoHoja.MENUDA_CONTADA, pesos(-1));
        assertThatThrownBy(() -> HojaLiquidacion.crear(null, HOY, negativa))
                .isInstanceOf(PrecioInvalidoException.class);
    }

    @Test
    void laDiferenciaEsElCambioDelTotal() {
        HojaLiquidacion ayer = HojaLiquidacion.crear(null, HOY.minusDays(1), montos());
        Map<ConceptoHoja, Dinero> m = montos();
        m.put(ConceptoHoja.BANCO, pesos(50_500_000));
        assertThat(HojaLiquidacion.crear(null, HOY, m).diferenciaCon(ayer)).isEqualTo(pesos(500_000));
        m.put(ConceptoHoja.BANCO, pesos(49_499_999));
        assertThat(HojaLiquidacion.crear(null, HOY, m).diferenciaCon(ayer)).isEqualTo(pesos(-500_001));
    }

    @Test
    void laMenudaNoCuentaParaSaberSiQuedoDesactualizada() {
        HojaLiquidacion guardada = HojaLiquidacion.crear(null, HOY, montos());

        Map<ConceptoHoja, Dinero> otraMenuda = montos();
        otraMenuda.put(ConceptoHoja.MENUDA_CONTADA, pesos(0));
        assertThat(guardada.mismosAutomaticos(new HojaLiquidacion(null, HOY, otraMenuda, null)))
                .isTrue();

        Map<ConceptoHoja, Dinero> otroFiado = montos();
        otroFiado.put(ConceptoHoja.FIADOS_BODEGA, pesos(20_000_001));
        assertThat(guardada.mismosAutomaticos(new HojaLiquidacion(null, HOY, otroFiado, null)))
                .isFalse();
    }
}
