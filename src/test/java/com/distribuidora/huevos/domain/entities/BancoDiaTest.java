package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;

import com.distribuidora.huevos.domain.enums.ConceptoBanco;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BancoDiaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 1);

    private static Dinero pesos(long v) {
        return Dinero.de(BigDecimal.valueOf(v));
    }

    @Test
    void saldoFinalSumaEntradasSinGananciaYRestaPagos() {
        BancoDia banco = BancoDia.crear(
                null,
                HOY,
                pesos(10_000_000),
                Map.of(
                        ConceptoBanco.EFECTIVO_BODEGA, pesos(2_000_000),
                        ConceptoBanco.GANANCIA_BODEGA, pesos(300_000),
                        ConceptoBanco.EFECTIVO_RUTA, pesos(3_500_000),
                        ConceptoBanco.EFECTIVO_MAYORISTAS, pesos(50_000),
                        ConceptoBanco.TRANSFERENCIAS_BODEGA, pesos(100_000),
                        ConceptoBanco.TRANSFERENCIAS_RUTA, pesos(400_000),
                        ConceptoBanco.TRANSFERENCIAS_MAYORISTAS, pesos(200_000),
                        ConceptoBanco.PAGOS_PROVEEDORES, pesos(5_000_000)));

        // 10.000.000 + 2.000.000 − 300.000 + 3.500.000 + 50.000 + 100.000 + 400.000 + 200.000 − 5.000.000
        assertThat(banco.saldoFinal()).isEqualTo(pesos(10_950_000));
    }

    @Test
    void lasMonedasGuardadasEnLaMenudaSalenDelEfectivoYLosBilletesQueLlegaronPorEllasEntran() {
        BancoDia banco = BancoDia.crear(
                null,
                HOY,
                pesos(1_000_000),
                Map.of(
                        ConceptoBanco.EFECTIVO_BODEGA, pesos(400_000),
                        ConceptoBanco.MONEDAS_A_MENUDA, pesos(120_000),
                        ConceptoBanco.BILLETES_POR_MONEDAS, pesos(50_000)));

        // 1.000.000 + 400.000 − 120.000 + 50.000
        assertThat(banco.saldoFinal()).isEqualTo(pesos(1_330_000));
    }

    @Test
    void conceptosSinMovimientoValenCeroYElSaldoPuedeQuedarNegativo() {
        BancoDia banco = BancoDia.crear(null, HOY, pesos(100), Map.of(ConceptoBanco.PAGOS_PROVEEDORES, pesos(300)));
        assertThat(banco.monto(ConceptoBanco.EFECTIVO_RUTA)).isEqualTo(Dinero.cero());
        assertThat(banco.saldoFinal()).isEqualTo(pesos(-200));
    }

    @Test
    void detectaCuandoLoGuardadoYaNoCoincide() {
        BancoDia guardado = BancoDia.crear(null, HOY, pesos(100), Map.of(ConceptoBanco.EFECTIVO_BODEGA, pesos(50)));
        BancoDia igual = BancoDia.crear(null, HOY, pesos(100), Map.of(ConceptoBanco.EFECTIVO_BODEGA, pesos(50)));
        BancoDia otro = BancoDia.crear(null, HOY, pesos(100), Map.of(ConceptoBanco.EFECTIVO_BODEGA, pesos(60)));
        assertThat(guardado.mismosValores(igual)).isTrue();
        assertThat(guardado.mismosValores(otro)).isFalse();
    }
}
