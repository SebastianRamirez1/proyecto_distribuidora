package com.distribuidora.huevos.domain.valueobjects;

import com.distribuidora.huevos.domain.enums.TipoProducto;

/**
 * Una fila del bloque de inventario de la hoja de liquidación, para un tipo de huevo.
 *
 * @param sistema canastas que la app tiene en la bodega principal
 * @param contado canastas contadas a mano en la bodega (arqueo); nulo si no se contó
 * @param ubicaciones canastas en las otras ubicaciones, según la cuenta de la app
 * @param precioBase precio de liquidación por canasta que pone el dueño
 */
public record LineaLiquidacion(TipoProducto tipo, double sistema, Double contado, int ubicaciones, Dinero precioBase) {

    /** Canastas en la bodega: las contadas si hubo arqueo; si no, las del sistema. */
    public double bodega() {
        return contado != null ? contado : sistema;
    }

    public double canastas() {
        return bodega() + ubicaciones;
    }

    /** Contado − sistema; nulo si no se contó. Negativo = faltan canastas. */
    public Double diferencia() {
        return contado == null ? null : contado - sistema;
    }
}
