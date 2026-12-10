package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Canastas cargadas a la bodega principal, fechadas con la jornada: el huevo que llegó ese día. Sirve
 * para saber cuánto huevo entró y compararlo con la deuda registrada a proveedores.
 */
public record EntradaInventario(
        Long id, LocalDate fecha, TipoProducto tipoProducto, int cantidad, LocalDateTime registradoEn) {

    public static EntradaInventario nueva(LocalDate fecha, TipoProducto tipoProducto, int cantidad) {
        return new EntradaInventario(null, fecha, tipoProducto, cantidad, LocalDateTime.now());
    }
}
