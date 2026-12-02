package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.TipoCliente;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class CrearClienteCommand {

    @NotBlank(message = "El nombre del cliente es obligatorio")
    @Size(max = 100, message = "El nombre admite máximo 100 caracteres")
    private String nombre;

    @NotNull(message = "El tipo de cliente es obligatorio")
    private TipoCliente tipo;

    // Requeridos si tipo == ESPECIAL
    @DecimalMin(value = "0", message = "El precio especial no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio especial admite hasta 10 enteros y 2 decimales")
    private BigDecimal precioEspecialExtra;

    @DecimalMin(value = "0", message = "El precio especial no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio especial admite hasta 10 enteros y 2 decimales")
    private BigDecimal precioEspecialAA;

    @DecimalMin(value = "0", message = "El precio especial no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio especial admite hasta 10 enteros y 2 decimales")
    private BigDecimal precioEspecialA;

    @DecimalMin(value = "0", message = "El precio especial no puede ser negativo")
    @Digits(integer = 10, fraction = 2, message = "El precio especial admite hasta 10 enteros y 2 decimales")
    private BigDecimal precioEspecialB;

    // Opcionales (descuento por volumen para clientes ESPECIAL)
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

    public CrearClienteCommand() {}

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public TipoCliente getTipo() {
        return tipo;
    }

    public void setTipo(TipoCliente tipo) {
        this.tipo = tipo;
    }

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

    /** Notas internas opcionales sobre el cliente. */
    @Size(max = 1000, message = "Las notas admite máximo 1000 caracteres")
    private String notas;

    public String getNotas() {
        return notas;
    }

    public void setNotas(String notas) {
        this.notas = notas;
    }
}
