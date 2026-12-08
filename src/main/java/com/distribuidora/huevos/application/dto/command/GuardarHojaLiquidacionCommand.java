package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Lo único que se escribe a mano en la hoja: la menuda. El resto lo calcula el servidor. */
public record GuardarHojaLiquidacionCommand(
        @NotNull(message = "Escribe la menuda contada (C), aunque sea cero")
        @DecimalMin(value = "0", message = "La menuda contada no puede ser negativa")
        @Digits(integer = 12, fraction = 2, message = "La menuda contada admite hasta 12 enteros y 2 decimales")
        BigDecimal menudaContada,

        /** Monedas de 200, 100 y 50 (estimadas). Nulo: se usa la de la hoja anterior. */
        @DecimalMin(value = "0", message = "Las monedas estimadas no pueden ser negativas")
        @Digits(integer = 12, fraction = 2, message = "Las monedas estimadas admiten hasta 12 enteros y 2 decimales")
        BigDecimal menudaEstimada,

        @NotNull(message = "Escribe los regueros (R), aunque sean cero")
        @DecimalMin(value = "0", message = "Los regueros no pueden ser negativos")
        @Digits(integer = 12, fraction = 2, message = "Los regueros admiten hasta 12 enteros y 2 decimales")
        BigDecimal reguero) {}
