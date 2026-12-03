package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Cargo o pago a un proveedor. {@code desdeBanco} solo cuenta en los pagos. Sin jornadaId se usa
 * la jornada abierta.
 */
public record MovimientoProveedorCommand(
        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
        @Digits(integer = 12, fraction = 2, message = "El monto admite hasta 12 enteros y 2 decimales")
        BigDecimal monto,

        @Size(max = 300, message = "La descripción admite máximo 300 caracteres")
        String descripcion,

        boolean desdeBanco,
        Long jornadaId) {}
