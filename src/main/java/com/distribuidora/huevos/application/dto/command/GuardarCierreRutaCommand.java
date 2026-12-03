package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** Totales que entrega la ruta al final del día. */
public record GuardarCierreRutaCommand(
        @NotNull(message = "Faltan los fiados por barrio") @Size(max = 50, message = "Máximo 50 barrios")
        List<@Valid Fiado> fiados,

        @NotNull(message = "El efectivo es obligatorio")
        @DecimalMin(value = "0", message = "El efectivo no puede ser negativo")
        @Digits(integer = 12, fraction = 2, message = "El efectivo admite hasta 12 enteros y 2 decimales")
        BigDecimal efectivo,

        @NotNull(message = "Las transferencias son obligatorias")
        @DecimalMin(value = "0", message = "Las transferencias no pueden ser negativas")
        @Digits(integer = 12, fraction = 2, message = "Las transferencias admiten hasta 12 enteros y 2 decimales")
        BigDecimal transferencias,

        @NotNull(message = "El reguero es obligatorio")
        @DecimalMin(value = "0", message = "El reguero no puede ser negativo")
        @Digits(integer = 12, fraction = 2, message = "El reguero admite hasta 12 enteros y 2 decimales")
        BigDecimal reguero) {

    public record Fiado(
            @NotNull(message = "El barrio es obligatorio") Long barrioId,

            @NotNull(message = "El total de fiados es obligatorio")
            @DecimalMin(value = "0", message = "Los fiados no pueden ser negativos")
            @Digits(integer = 12, fraction = 2, message = "Los fiados admiten hasta 12 enteros y 2 decimales")
            BigDecimal total) {}
}
