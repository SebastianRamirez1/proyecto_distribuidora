package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.OrigenRetiro;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Dinero que sale del efectivo del día o del banco, con un concepto escrito a mano. */
public record RegistrarRetiroCommand(
        @NotNull(message = "Indica si el dinero sale del efectivo o del banco")
        OrigenRetiro origen,

        @NotBlank(message = "El concepto es obligatorio")
        @Size(max = 100, message = "El concepto admite máximo 100 caracteres")
        String concepto,

        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
        @Digits(integer = 12, fraction = 2, message = "El monto admite hasta 12 enteros y 2 decimales")
        BigDecimal monto) {}
