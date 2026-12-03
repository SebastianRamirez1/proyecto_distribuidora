package com.distribuidora.huevos.domain.enums;

/**
 * Renglones de la hoja de banco del día. {@code suma}: entra al banco; si no, sale.
 *
 * <p>El efectivo entra sin las ganancias: el de la bodega se registra completo y la ganancia se
 * resta en su propio renglón; el de la ruta ya llega sin ganancia.
 */
public enum ConceptoBanco {
    EFECTIVO_BODEGA(true),
    GANANCIA_BODEGA(false),
    EFECTIVO_RUTA(true),
    EFECTIVO_MAYORISTAS(true),
    TRANSFERENCIAS_BODEGA(true),
    TRANSFERENCIAS_RUTA(true),
    TRANSFERENCIAS_MAYORISTAS(true),
    PAGOS_PROVEEDORES(false);

    private final boolean suma;

    ConceptoBanco(boolean suma) {
        this.suma = suma;
    }

    public boolean isSuma() {
        return suma;
    }
}
