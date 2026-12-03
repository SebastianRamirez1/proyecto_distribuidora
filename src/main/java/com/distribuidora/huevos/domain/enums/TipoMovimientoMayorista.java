package com.distribuidora.huevos.domain.enums;

/** Movimientos de la cuenta de un mayorista. Los cargos suben el saldo; los abonos lo bajan. */
public enum TipoMovimientoMayorista {
    /** Deuda que traía del cuaderno al empezar a usar la app. Cargo. */
    SALDO_INICIAL,
    /** Huevo llevado a precio especial. Cargo. Descuenta del inventario de la bodega. */
    VENTA,
    /** Pago en efectivo o transferencia. */
    ABONO;

    public boolean esCargo() {
        return this != ABONO;
    }
}
