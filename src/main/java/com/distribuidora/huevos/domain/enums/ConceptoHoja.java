package com.distribuidora.huevos.domain.enums;

/**
 * Renglones de la hoja de liquidación del día. Todos suman al total (lo que se debe va en negativo). {@code manual}: se cuenta a
 * mano y se escribe (la menuda); los demás salen de lo que ya está registrado en la app.
 */
public enum ConceptoHoja {
    /** Lo que deben los clientes de la bodega (deudores de la app). */
    FIADOS_BODEGA(false),
    /** Total de los cuadernos de la ruta, del cierre de ruta del día. */
    FIADOS_RUTA(false),
    /** Valor del huevo a precio de liquidación, de la liquidación del inventario del día. */
    INVENTARIO(false),
    /** C: menuda contada en bolsitas. */
    MENUDA_CONTADA(true),
    /** R: regueros de la bodega más el que trae la ruta. */
    REGUERO(true),
    /** Lo que deben entre todos los mayoristas. */
    MAYORISTAS(false),
    /** Lo que se les debe a los proveedores (carros de huevo…). Resta: se guarda en negativo. */
    PROVEEDORES(false),
    /** Saldo final de la hoja de banco del día. */
    BANCO(false);

    private final boolean manual;

    ConceptoHoja(boolean manual) {
        this.manual = manual;
    }

    public boolean isManual() {
        return manual;
    }
}
