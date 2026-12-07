package com.distribuidora.huevos.domain.entities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.distribuidora.huevos.domain.enums.OrigenRetiro;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RetiroTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 7);
    private static final Dinero MIL = Dinero.de(BigDecimal.valueOf(1000));

    @Test
    void nuevoGuardaElConceptoSinEspacios() {
        Retiro r = Retiro.nuevo(HOY, OrigenRetiro.BANCO, "  Pago arriendo ", MIL);
        assertThat(r.getConcepto()).isEqualTo("Pago arriendo");
        assertThat(r.getOrigen()).isEqualTo(OrigenRetiro.BANCO);
        assertThat(r.getRegistradoEn()).isNotNull();
    }

    @Test
    void exigeOrigenConceptoYMontoPositivo() {
        assertThatThrownBy(() -> Retiro.nuevo(HOY, null, "x", MIL)).isInstanceOf(CantidadInvalidaException.class);
        assertThatThrownBy(() -> Retiro.nuevo(HOY, OrigenRetiro.EFECTIVO, " ", MIL))
                .isInstanceOf(CantidadInvalidaException.class);
        assertThatThrownBy(() -> Retiro.nuevo(HOY, OrigenRetiro.EFECTIVO, "x", Dinero.cero()))
                .isInstanceOf(CantidadInvalidaException.class);
    }
}
