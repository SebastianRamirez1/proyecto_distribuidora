package com.distribuidora.huevos.domain.enums;

/** Qué pasó con el huevo dañado: sale del inventario, salvo el que repone el proveedor. */
public enum MotivoMerma {
    ROTO(false),
    PODRIDO(false),
    /** Un cliente devolvió huevo malo y se le dio bueno: el bueno sale y la venta no cambia. */
    CAMBIO_CLIENTE(false),
    OTRO(false),
    /** El proveedor repuso huevo dañado: entra huevo bueno sin deuda nueva. */
    REPUESTO(true);

    private final boolean entra;

    MotivoMerma(boolean entra) {
        this.entra = entra;
    }

    /** Verdadero si el huevo entra al inventario; falso si sale. */
    public boolean isEntra() {
        return entra;
    }
}
