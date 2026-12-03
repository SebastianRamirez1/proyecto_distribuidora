package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class GastoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 1);

    @Test
    void creaGastoConConceptoRecortado() {
        Gasto g = Gasto.nuevo(HOY, "  Bolsas  ", Dinero.de(new BigDecimal("12000")));

        assertThat(g.getConcepto()).isEqualTo("Bolsas");
        assertThat(g.getFecha()).isEqualTo(HOY);
        assertThat(g.getMonto().getValor()).isEqualByComparingTo("12000");
        assertThat(g.getRegistradoEn()).isNotNull();
    }

    @Test
    void rechazaConceptoVacio() {
        assertThatThrownBy(() -> Gasto.nuevo(HOY, "  ", Dinero.de(BigDecimal.TEN)))
                .isInstanceOf(CantidadInvalidaException.class);
    }

    @Test
    void rechazaMontoCeroONegativo() {
        assertThatThrownBy(() -> Gasto.nuevo(HOY, "Comida", Dinero.de(BigDecimal.ZERO)))
                .isInstanceOf(CantidadInvalidaException.class);
        assertThatThrownBy(() -> Gasto.nuevo(HOY, "Comida", Dinero.de(new BigDecimal("-1"))))
                .isInstanceOf(CantidadInvalidaException.class);
    }
}
