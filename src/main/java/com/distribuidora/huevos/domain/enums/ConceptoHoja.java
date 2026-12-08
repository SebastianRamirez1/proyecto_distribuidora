package com.distribuidora.huevos.domain.enums;

/**
 * Renglones de la hoja de liquidación del día. Todos suman al total. {@code manual}: se cuenta a
 * mano y se escribe (la menuda); los demás salen de lo que ya está registrado en la app.
 */
public enum ConceptoHoja {
    /** Lo que deben los clientes de la bodega (deudores de la app). */
    FIADOS_BODEGA(false),
    /** Total de los cuadernos de la ruta, del cierre de ruta del día. */
    FIADOS_RUTA(false),
    /** Valor del huevo a precio de liquidación, de la liquidación del inventario del día. */
    INVENTARIO(false),
    /** C: monedas de 1.000 y 500 de los frascos, contadas. */
    MENUDA_CONTADA(true),
    /**
     * Monedas de 200, 100 y 50: no se cuentan, se estiman. Si no se escribe, se toma la de la hoja
     * anterior.
     */
    MENUDA_ESTIMADA(true),
    /** R: regueros y bolsas de monedas de la mesa, de la bodega más el que trae la ruta. */
    REGUERO(true),
    /** Lo que deben entre todos los mayoristas. */
    MAYORISTAS(false),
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
