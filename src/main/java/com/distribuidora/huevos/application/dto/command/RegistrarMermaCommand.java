package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.MotivoMerma;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Huevo dañado o repuesto por el proveedor. {@code tipoProducto} admite medias canastas (solo en la
 * bodega principal). {@code ubicacionId}: de dónde sale o a dónde entra; null = bodega principal.
 */
public record RegistrarMermaCommand(
        @NotNull(message = "Indica qué pasó con el huevo") MotivoMerma motivo,

        @NotNull(message = "El tipo de huevo es obligatorio")
        TipoProducto tipoProducto,

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1")
        @Max(value = 100000, message = "La cantidad máxima es 100000")
        Integer cantidad,

        Long ubicacionId,

        @Size(max = 100, message = "La nota admite máximo 100 caracteres")
        String nota) {}
