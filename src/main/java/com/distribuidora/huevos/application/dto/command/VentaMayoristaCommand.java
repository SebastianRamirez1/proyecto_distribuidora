package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Huevo que lleva un mayorista a precio acordado. Sin jornadaId se usa la jornada abierta.
 * {@code ubicacionId}: de dónde sale el huevo; null = bodega principal.
 */
public record VentaMayoristaCommand(
        @NotNull(message = "El tipo de huevo es obligatorio")
        TipoProducto tipoProducto,

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        @Max(value = 100000, message = "La cantidad máxima es 100000")
        Integer cantidad,

        @NotNull(message = "El precio por canasta es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio debe ser mayor a cero")
        @Digits(integer = 10, fraction = 2, message = "El precio admite hasta 10 enteros y 2 decimales")
        BigDecimal precioUnitario,

        Long jornadaId,

        Long ubicacionId) {}
