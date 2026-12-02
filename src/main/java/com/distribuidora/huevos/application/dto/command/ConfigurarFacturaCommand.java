package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class ConfigurarFacturaCommand {

    @NotBlank(message = "La razón social es obligatoria")
    @Size(max = 200, message = "La razón social admite máximo 200 caracteres")
    private String razonSocial;

    @NotBlank(message = "El NIT es obligatorio")
    @Size(max = 20, message = "El NIT admite máximo 20 caracteres")
    private String nit;

    @Size(max = 200, message = "La dirección admite máximo 200 caracteres")
    private String direccion;

    @Size(max = 100, message = "La ciudad admite máximo 100 caracteres")
    private String ciudad;

    @Size(max = 50, message = "El teléfono admite máximo 50 caracteres")
    private String telefono;

    @Size(max = 150, message = "El régimen admite máximo 150 caracteres")
    private String regimen;

    // Resolución DIAN (puede estar vacía si aún no la tiene)
    @Size(max = 50, message = "El número de resolución admite máximo 50 caracteres")
    private String resolucionNumero;

    private LocalDate resolucionFecha;

    @Size(max = 10, message = "El prefijo admite máximo 10 caracteres")
    private String resolucionPrefijo;

    @PositiveOrZero(message = "El rango de resolución no puede ser negativo")
    private Integer resolucionDesde;

    @PositiveOrZero(message = "El rango de resolución no puede ser negativo")
    private Integer resolucionHasta;

    public ConfigurarFacturaCommand() {}

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getNit() {
        return nit;
    }

    public void setNit(String nit) {
        this.nit = nit;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getRegimen() {
        return regimen;
    }

    public void setRegimen(String regimen) {
        this.regimen = regimen;
    }

    public String getResolucionNumero() {
        return resolucionNumero;
    }

    public void setResolucionNumero(String resolucionNumero) {
        this.resolucionNumero = resolucionNumero;
    }

    public LocalDate getResolucionFecha() {
        return resolucionFecha;
    }

    public void setResolucionFecha(LocalDate resolucionFecha) {
        this.resolucionFecha = resolucionFecha;
    }

    public String getResolucionPrefijo() {
        return resolucionPrefijo;
    }

    public void setResolucionPrefijo(String resolucionPrefijo) {
        this.resolucionPrefijo = resolucionPrefijo;
    }

    public Integer getResolucionDesde() {
        return resolucionDesde;
    }

    public void setResolucionDesde(Integer resolucionDesde) {
        this.resolucionDesde = resolucionDesde;
    }

    public Integer getResolucionHasta() {
        return resolucionHasta;
    }

    public void setResolucionHasta(Integer resolucionHasta) {
        this.resolucionHasta = resolucionHasta;
    }
}
