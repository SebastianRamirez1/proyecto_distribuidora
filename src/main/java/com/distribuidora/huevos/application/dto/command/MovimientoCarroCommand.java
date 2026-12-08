package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.TipoMovimientoCarro;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Cargar canastas al carro (CARGA) o devolverlas (DEVOLUCION). {@code ubicacionId}: de dónde salen
 * o a dónde vuelven; null = bodega principal. {@code paraSiguiente}: la carga es para la ruta de
 * mañana, o el sobrante se queda en el carro para mañana.
 */
public record MovimientoCarroCommand(
        @NotNull(message = "Indica si es una carga o una devolución")
        TipoMovimientoCarro tipo,

        @NotNull(message = "El tipo de huevo es obligatorio")
        TipoProducto tipoProducto,

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        @Max(value = 100000, message = "La cantidad máxima es 100000")
        Integer cantidad,

        Long ubicacionId,

        boolean paraSiguiente) {}
