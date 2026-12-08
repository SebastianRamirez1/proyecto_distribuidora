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
    GANANCIA_MAYORISTAS
}
