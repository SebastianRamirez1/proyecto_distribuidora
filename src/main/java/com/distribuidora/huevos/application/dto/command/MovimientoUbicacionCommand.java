package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.TipoMovimientoUbicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dejar (ENTRADA) o sacar (SALIDA) huevo de una ubicación. {@code conBodega}: viene de la bodega
 * principal o va a ella. Sin jornadaId se usa la jornada abierta.
 */
public record MovimientoUbicacionCommand(
        @NotNull(message = "Indica si se deja o se saca huevo")
        TipoMovimientoUbicacion tipo,

        @NotNull(message = "El tipo de huevo es obligatorio")
        TipoProducto tipoProducto,

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        @Max(value = 100000, message = "La cantidad máxima es 100000")
        Integer cantidad,

        boolean conBodega,

        @Size(max = 300, message = "La descripción admite máximo 300 caracteres")
        String descripcion,

        Long jornadaId) {}
