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
    /** C: menuda contada, las bolsas aparte del cajón. */
    MENUDA_CONTADA(true),
    /**
     * R: regueros contados: el tarro de monedas de 1.000 y 500, las bolsitas de la mesa para
     * rellenar los tarros y el reguero que trae la ruta.
     */
    REGUERO(true),
    /**
     * R (estimado): el tarro de monedas de 200, 100 y 50. No se cuenta: si no se escribe, se toma el
     * de la hoja anterior.
     */
    MENUDA_ESTIMADA(true),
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
