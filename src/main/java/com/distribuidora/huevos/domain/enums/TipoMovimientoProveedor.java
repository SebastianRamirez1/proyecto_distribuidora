package com.distribuidora.huevos.domain.enums;

/** Movimientos de la deuda con un proveedor. Los cargos suben lo que se debe; los pagos lo bajan. */
public enum TipoMovimientoProveedor {
    /** Deuda que venía del cuaderno al empezar a usar la app. */
    SALDO_INICIAL,
    /** Deuda nueva: un carro de huevo, un pedido… */
    CARGO,
    /** Pago al proveedor, desde el banco del día o con otro dinero. */
    PAGO;

    public boolean esCargo() {
        return this != PAGO;
    }
}
