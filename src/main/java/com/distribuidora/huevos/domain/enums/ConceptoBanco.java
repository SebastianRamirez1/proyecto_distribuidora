package com.distribuidora.huevos.domain.enums;

/**
 * Renglones de la hoja de banco del día. {@code suma}: entra al banco; si no, sale.
 *
 * <p>El efectivo entra sin las ganancias: el de la bodega se registra completo y la ganancia se
 * resta en su propio renglón; el de la ruta ya llega sin ganancia. Los retiros del dueño (del
 * efectivo o del banco) salen en sus propios renglones.
 *
 * <p>Las monedas de un pago que se guardan en la menuda salen del efectivo, porque se cuentan en la
 * hoja con C y R. Al revés, los billetes que entran a cambio de monedas suman.
 */
public enum ConceptoBanco {
    EFECTIVO_BODEGA(true),
    GANANCIA_BODEGA(false),
    EFECTIVO_RUTA(true),
    EFECTIVO_MAYORISTAS(true),
    MONEDAS_A_MENUDA(false),
    BILLETES_POR_MONEDAS(true),
    TRANSFERENCIAS_BODEGA(true),
    TRANSFERENCIAS_RUTA(true),
    TRANSFERENCIAS_MAYORISTAS(true),
    PAGOS_PROVEEDORES(false),
    RETIROS_EFECTIVO(false),
    RETIROS_BANCO(false);

    private final boolean suma;

    ConceptoBanco(boolean suma) {
        this.suma = suma;
    }

    public boolean isSuma() {
        return suma;
    }
}
