package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.BancoDia;
import com.distribuidora.huevos.domain.enums.ConceptoBanco;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Hoja de banco del día.
 *
 * <ul>
 *   <li>{@code guardado}: ya se guardó (si no, es el cálculo con los datos de ahora).
 *   <li>{@code editable}: la jornada sigue abierta o en cierre.
 *   <li>{@code requiereSaldoInicial}: no hay un día anterior guardado; hay que escribir el saldo
 *       inicial.
 *   <li>{@code desactualizado}: lo guardado ya no coincide con los datos actuales (se registró o
 *       anuló algo después); hay que volver a guardar.
 *   <li>{@code disponible}: lo que hay en el banco con los datos de ahora (pagos a proveedores
 *       incluidos), aunque lo guardado esté desactualizado. Es lo que se puede abonar.
 * </ul>
 */
public record BancoDiaResponse(
        LocalDate fecha,
        boolean guardado,
        boolean editable,
        boolean requiereSaldoInicial,
        boolean desactualizado,
        LocalDateTime guardadoEn,
        BigDecimal saldoAnterior,
        List<Linea> lineas,
        BigDecimal saldoFinal,
        BigDecimal disponible) {

    public record Linea(ConceptoBanco concepto, boolean suma, BigDecimal monto) {}

    public static BancoDiaResponse de(
            BancoDia banco,
            boolean guardado,
            boolean editable,
            boolean requiereSaldoInicial,
            boolean desactualizado,
            Dinero disponible) {
        return new BancoDiaResponse(
                banco.getFecha(),
                guardado,
                editable,
                requiereSaldoInicial,
                desactualizado,
                guardado ? banco.getGuardadoEn() : null,
                banco.getSaldoAnterior().getValor(),
                Arrays.stream(ConceptoBanco.values())
                        .map(c -> new Linea(c, c.isSuma(), banco.monto(c).getValor()))
                        .toList(),
                banco.saldoFinal().getValor(),
                disponible.getValor());
    }
}
