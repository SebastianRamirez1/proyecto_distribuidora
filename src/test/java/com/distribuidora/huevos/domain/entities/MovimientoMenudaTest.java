package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMenuda;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MovimientoMenudaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 24);
    private static final Dinero CINCUENTA_MIL = Dinero.de(BigDecimal.valueOf(50_000));

    private static MovimientoMenuda nuevo(TipoMovimientoMenuda tipo, ConceptoHoja lugar, Dinero monto, String nota) {
        return MovimientoMenuda.nuevo(HOY, tipo, lugar, monto, nota);
    }

    @Test
    void lasMonedasQueEntranSubenLaMenudaYLasQueSalenLaBajan() {
        assertThat(nuevo(TipoMovimientoMenuda.ENTRA, ConceptoHoja.MENUDA_CONTADA, CINCUENTA_MIL, null)
                        .efecto())
                .isEqualTo(CINCUENTA_MIL);
        assertThat(nuevo(TipoMovimientoMenuda.SALE, ConceptoHoja.REGUERO, CINCUENTA_MIL, null)
                        .efecto())
                .isEqualTo(Dinero.de(BigDecimal.valueOf(-50_000)));
    }

    @Test
    void laNotaEsOpcionalYSeGuardaSinEspacios() {
        assertThat(nuevo(TipoMovimientoMenuda.ENTRA, ConceptoHoja.REGUERO, CINCUENTA_MIL, "  Tienda la 10 ")
                        .nota())
                .isEqualTo("Tienda la 10");
        assertThat(nuevo(TipoMovimientoMenuda.ENTRA, ConceptoHoja.REGUERO, CINCUENTA_MIL, "  ")
                        .nota())
                .isNull();
    }

    @Test
    void soloVanEnUnRenglonDeLaMenudaYConMontoPositivo() {
        for (ConceptoHoja lugar : ConceptoHoja.values()) {
            if (!lugar.isManual()) {
                assertThatThrownBy(() -> nuevo(TipoMovimientoMenuda.ENTRA, lugar, CINCUENTA_MIL, null))
                        .isInstanceOf(CantidadInvalidaException.class);
            }
        }
        assertThatThrownBy(() -> nuevo(TipoMovimientoMenuda.ENTRA, null, CINCUENTA_MIL, null))
                .isInstanceOf(CantidadInvalidaException.class);
        assertThatThrownBy(() -> nuevo(null, ConceptoHoja.REGUERO, CINCUENTA_MIL, null))
                .isInstanceOf(CantidadInvalidaException.class);
        assertThatThrownBy(() -> nuevo(TipoMovimientoMenuda.SALE, ConceptoHoja.REGUERO, Dinero.cero(), null))
                .isInstanceOf(CantidadInvalidaException.class);
    }
}
