package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMenuda;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Monedas que entran a la menuda o salen de ella en una jornada. La plata solo cambia de sitio: no
 * cambia el total de la hoja.
 *
 * <p>Si un cliente paga con monedas, la venta ya las sumó al efectivo del día y al guardarlas se
 * vuelven a contar en la menuda: el movimiento las descuenta del efectivo. Al revés, si se cambian
 * monedas por billetes, la menuda baja y los billetes entran al efectivo.
 *
 * @param lugar renglón de la hoja donde se cuentan esas monedas: menuda contada (C), regueros (R) o
 *     el tarro de monedas pequeñas (R estimado)
 * @param nota quién pagó o por qué; nula si no se escribió
 */
public record MovimientoMenuda(
        Long id,
        LocalDate fecha,
        TipoMovimientoMenuda tipo,
        ConceptoHoja lugar,
        Dinero monto,
        String nota,
        LocalDateTime registradoEn) {

    public static MovimientoMenuda nuevo(
            LocalDate fecha, TipoMovimientoMenuda tipo, ConceptoHoja lugar, Dinero monto, String nota) {
        if (tipo == null) {
            throw new CantidadInvalidaException("Indica si las monedas entraron o salieron de la menuda");
        }
        if (lugar == null || !lugar.isManual()) {
            throw new CantidadInvalidaException(
                    "Las monedas van en el contado (C), los regueros (R) o el tarro de monedas pequeñas");
        }
        if (monto == null || monto.getValor().signum() <= 0) {
            throw new CantidadInvalidaException("El monto en monedas debe ser mayor a cero");
        }
        String limpia = nota == null || nota.isBlank() ? null : nota.trim();
        return new MovimientoMenuda(null, fecha, tipo, lugar, monto, limpia, LocalDateTime.now());
    }

    /** Efecto en la menuda: positivo si entran monedas, negativo si salen. */
    public Dinero efecto() {
        return tipo == TipoMovimientoMenuda.ENTRA ? monto : Dinero.cero().restar(monto);
    }
}
