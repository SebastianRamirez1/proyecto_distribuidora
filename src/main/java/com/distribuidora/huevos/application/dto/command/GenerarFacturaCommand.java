package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.TipoFactura;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class GenerarFacturaCommand {

    @NotNull(message = "El ID de la venta es obligatorio")
    private Long ventaId;

    @Size(max = 30, message = "El NIT del cliente admite máximo 30 caracteres")
    private String nitCliente; // opcional

    @Size(max = 200, message = "El nombre del cliente admite máximo 200 caracteres")
    private String nombreCliente; // opcional — sobreescribe el nombre del cliente registrado

    @NotNull(message = "El tipo de factura es obligatorio")
    private TipoFactura tipo = TipoFactura.MANUAL;

    public GenerarFacturaCommand() {}

    public Long getVentaId() {
        return ventaId;
    }

    public void setVentaId(Long ventaId) {
        this.ventaId = ventaId;
    }

    public String getNitCliente() {
        return nitCliente;
    }

    public void setNitCliente(String nitCliente) {
        this.nitCliente = nitCliente;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }

    public TipoFactura getTipo() {
        return tipo;
    }

    public void setTipo(TipoFactura tipo) {
        this.tipo = tipo;
    }
}
