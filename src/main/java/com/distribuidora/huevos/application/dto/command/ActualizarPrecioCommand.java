package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public class ActualizarPrecioCommand {

    @NotNull(message = "El precio especial EXTRA es obligatorio")
    @DecimalMin(value = "0", message = "El precio especial EXTRA no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio especial admite hasta 10 enteros y 2 decimales")
    private BigDecimal precioEspecialExtra;

    @NotNull(message = "El precio especial AA es obligatorio")
    @DecimalMin(value = "0", message = "El precio especial AA no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio especial admite hasta 10 enteros y 2 decimales")
    private BigDecimal precioEspecialAA;

    @NotNull(message = "El precio especial A es obligatorio")
    @DecimalMin(value = "0", message = "El precio especial A no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio especial admite hasta 10 enteros y 2 decimales")
    private BigDecimal precioEspecialA;

    @NotNull(message = "El precio especial B es obligatorio")
    @DecimalMin(value = "0", message = "El precio especial B no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio especial admite hasta 10 enteros y 2 decimales")
    private BigDecimal precioEspecialB;

    // Opcionales: si se envían los cinco, se actualiza también el descuento por volumen
    @PositiveOrZero(message = "El umbral de descuento no puede ser negativo")
    @Max(value = 100000, message = "El umbral de descuento es demasiado alto")
    private Integer descuentoDesdeCanastas;

    @DecimalMin(value = "0", message = "El precio con descuento no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio con descuento admite hasta 10 enteros y 2 decimales")
    private BigDecimal descuentoPrecioExtra;

    @DecimalMin(value = "0", message = "El precio con descuento no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio con descuento admite hasta 10 enteros y 2 decimales")
    private BigDecimal descuentoPrecioAA;

    @DecimalMin(value = "0", message = "El precio con descuento no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio con descuento admite hasta 10 enteros y 2 decimales")
    private BigDecimal descuentoPrecioA;

    @DecimalMin(value = "0", message = "El precio con descuento no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio con descuento admite hasta 10 enteros y 2 decimales")
    private BigDecimal descuentoPrecioB;

    public ActualizarPrecioCommand() {}

    public BigDecimal getPrecioEspecialExtra() {
        return precioEspecialExtra;
    }

    public void setPrecioEspecialExtra(BigDecimal v) {
        this.precioEspecialExtra = v;
    }

    public BigDecimal getPrecioEspecialAA() {
        return precioEspecialAA;
    }

    public void setPrecioEspecialAA(BigDecimal v) {
        this.precioEspecialAA = v;
    }

    public BigDecimal getPrecioEspecialA() {
        return precioEspecialA;
    }

    public void setPrecioEspecialA(BigDecimal v) {
        this.precioEspecialA = v;
    }

    public BigDecimal getPrecioEspecialB() {
        return precioEspecialB;
    }

    public void setPrecioEspecialB(BigDecimal v) {
        this.precioEspecialB = v;
    }

    public Integer getDescuentoDesdeCanastas() {
        return descuentoDesdeCanastas;
    }

    public void setDescuentoDesdeCanastas(Integer v) {
        this.descuentoDesdeCanastas = v;
    }

    public BigDecimal getDescuentoPrecioExtra() {
        return descuentoPrecioExtra;
    }

    public void setDescuentoPrecioExtra(BigDecimal v) {
        this.descuentoPrecioExtra = v;
    }

    public BigDecimal getDescuentoPrecioAA() {
        return descuentoPrecioAA;
    }

    public void setDescuentoPrecioAA(BigDecimal v) {
        this.descuentoPrecioAA = v;
    }

    public BigDecimal getDescuentoPrecioA() {
        return descuentoPrecioA;
    }

    public void setDescuentoPrecioA(BigDecimal v) {
        this.descuentoPrecioA = v;
    }

    public BigDecimal getDescuentoPrecioB() {
        return descuentoPrecioB;
    }

    public void setDescuentoPrecioB(BigDecimal v) {
        this.descuentoPrecioB = v;
    }
}
