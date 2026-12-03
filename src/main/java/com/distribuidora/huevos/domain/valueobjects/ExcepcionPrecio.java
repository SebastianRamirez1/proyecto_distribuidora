package com.distribuidora.huevos.domain.valueobjects;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.math.BigDecimal;

/** Canastas de un tipo que se liquidan a un precio distinto del normal (otra carga, otro precio). */
public record ExcepcionPrecio(TipoProducto tipo, double cantidad, Dinero precio) {

    public Dinero valor() {
        return Dinero.de(precio.getValor().multiply(BigDecimal.valueOf(cantidad)));
    }
}
