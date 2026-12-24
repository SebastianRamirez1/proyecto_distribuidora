package com.distribuidora.huevos.domain.enums;

/** Monedas que pasan del efectivo del día a la menuda (C y R) o que salen de ella. */
public enum TipoMovimientoMenuda {
    /** Pagaron con monedas y se guardaron en la menuda: dejan de ser efectivo del día. */
    ENTRA,
    /** Se dieron monedas a cambio de billetes, que quedan con el efectivo del día. */
    SALE
}
