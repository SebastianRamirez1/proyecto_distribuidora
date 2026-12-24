package com.distribuidora.huevos.domain.enums;

/**
 * Motivos registrados en la app por los que el total de la hoja cambia de un día a otro sin que sea
 * un descuadre.
 */
public enum MotivoCambio {
    /** El dueño sacó plata (retiros y otros pagos): baja el total. */
    RETIROS,
    /** Gastos de la caja de la bodega: salen del efectivo y bajan el total. */
    GASTOS,
    /**
     * Ventas a mayoristas: la deuda sube al precio acordado y el inventario baja a precio de
     * liquidación; la diferencia sube el total.
     */
    GANANCIA_MAYORISTAS,
    /**
     * Huevo que llegó fiado (cargos a proveedores): sube el inventario y la deuda va aparte, fuera
     * de la hoja.
     */
    CARGOS_PROVEEDORES,
    /** Abonos a la deuda con proveedores desde el banco: bajan el banco. */
    ABONOS_PROVEEDORES,
    /** Huevo dañado, que baja el inventario, y el que repuso el proveedor, que lo sube. */
    MERMAS
}
