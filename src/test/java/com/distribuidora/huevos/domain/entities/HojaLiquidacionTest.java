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
    void avisaSoloCuandoLaDiferenciaPasaDelUmbral() {
        HojaLiquidacion ayer = HojaLiquidacion.crear(null, HOY.minusDays(1), montos());
        Map<ConceptoHoja, Dinero> m = montos();

        m.put(ConceptoHoja.BANCO, pesos(50_500_000));
        Dinero justo = HojaLiquidacion.crear(null, HOY, m).diferenciaCon(ayer);
        assertThat(justo).isEqualTo(pesos(500_000));
        assertThat(HojaLiquidacion.descuadreGrande(justo)).isFalse();

        m.put(ConceptoHoja.BANCO, pesos(49_499_999));
        Dinero abajo = HojaLiquidacion.crear(null, HOY, m).diferenciaCon(ayer);
        assertThat(abajo).isEqualTo(pesos(-500_001));
        assertThat(HojaLiquidacion.descuadreGrande(abajo)).isTrue();
    }

    @Test
    void loQueSeLeDebeALosProveedoresRestaDelTotal() {
        Map<ConceptoHoja, Dinero> m = montos();
        m.put(ConceptoHoja.PROVEEDORES, pesos(-25_000_000));
        assertThat(HojaLiquidacion.crear(null, HOY, m).total()).isEqualTo(pesos(126_800_000));
    }

    @Test
    void unRenglonQueLaHojaAnteriorNoTeniaNoEsDescuadre() {
        // La hoja de ayer se guardó antes de existir el renglón de proveedores
        HojaLiquidacion ayer = new HojaLiquidacion(1L, HOY.minusDays(1), montos(), null);
        Map<ConceptoHoja, Dinero> m = montos();
        m.put(ConceptoHoja.PROVEEDORES, pesos(-25_000_000));
        HojaLiquidacion hoy = HojaLiquidacion.crear(null, HOY, m);

        assertThat(ayer.getRenglones()).doesNotContain(ConceptoHoja.PROVEEDORES);
        assertThat(hoy.diferenciaCon(ayer)).isEqualTo(pesos(0));

        // Desde que las dos hojas lo tienen, sí cuenta
        Map<ConceptoHoja, Dinero> m2 = montos();
        m2.put(ConceptoHoja.PROVEEDORES, pesos(-26_000_000));
        HojaLiquidacion manana = HojaLiquidacion.crear(null, HOY.plusDays(1), m2);
        assertThat(manana.diferenciaCon(hoy)).isEqualTo(pesos(-1_000_000));
    }

    @Test
    void unRetiroDelDuenoNoEsDescuadre() {
        HojaLiquidacion ayer = HojaLiquidacion.crear(null, HOY.minusDays(1), montos());
        Map<ConceptoHoja, Dinero> m = montos();
        // El dueño sacó 3.000.000 del banco: el total baja eso mismo
        m.put(ConceptoHoja.BANCO, pesos(47_000_000));
        HojaLiquidacion hoy = HojaLiquidacion.crear(null, HOY, m);

        assertThat(HojaLiquidacion.descuadreGrande(hoy.diferenciaCon(ayer))).isTrue();
        Dinero sinRetiros = hoy.diferenciaCon(ayer, pesos(3_000_000));
        assertThat(sinRetiros).isEqualTo(pesos(0));
        assertThat(HojaLiquidacion.descuadreGrande(sinRetiros)).isFalse();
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
