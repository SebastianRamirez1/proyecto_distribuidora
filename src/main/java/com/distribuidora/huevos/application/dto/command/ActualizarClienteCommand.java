package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.TipoCliente;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class ActualizarClienteCommand {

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

    public ActualizarClienteCommand() {}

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
