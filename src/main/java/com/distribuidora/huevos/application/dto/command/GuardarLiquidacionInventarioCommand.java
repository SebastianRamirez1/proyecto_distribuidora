package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * Arqueo y precios de liquidación de una jornada. Las canastas del sistema y de las otras
 * ubicaciones no se envían: el servidor las toma en el momento de guardar.
 */
public record GuardarLiquidacionInventarioCommand(
        @NotNull(message = "Faltan las líneas por tipo de huevo") @Size(max = 4, message = "Máximo 4 tipos de huevo")
        List<@Valid Linea> lineas,

        @Size(max = 50, message = "Máximo 50 precios especiales")
        List<@Valid Excepcion> excepciones) {

    /** {@code contado} nulo = no se contó a mano ese tipo. */
    public record Linea(
            @NotNull(message = "El tipo de huevo es obligatorio")
            TipoProducto tipo,

            @DecimalMin(value = "0", message = "El conteo no puede ser negativo")
            @DecimalMax(value = "100000", message = "El conteo máximo es 100000")
            Double contado,

            @NotNull(message = "El precio de liquidación es obligatorio")
            @DecimalMin(value = "0", message = "El precio no puede ser negativo")
            @Digits(integer = 10, fraction = 2, message = "El precio admite hasta 10 enteros y 2 decimales")
            BigDecimal precioBase) {}

    public record Excepcion(
            @NotNull(message = "El tipo de huevo es obligatorio")
            TipoProducto tipo,

            @NotNull(message = "La cantidad es obligatoria")
            @DecimalMin(value = "0.5", message = "La cantidad mínima es media canasta")
            @DecimalMax(value = "100000", message = "La cantidad máxima es 100000")
            Double cantidad,

            @NotNull(message = "El precio es obligatorio")
            @DecimalMin(value = "0.01", message = "El precio debe ser mayor a cero")
            @Digits(integer = 10, fraction = 2, message = "El precio admite hasta 10 enteros y 2 decimales")
            BigDecimal precio) {}
}
