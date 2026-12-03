package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoMovimientoUbicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Huevo que se deja en una ubicación o se saca de ella, fechado con la jornada.
 *
 * <p>{@code conBodega} indica si el huevo viene de la bodega principal (entrada) o va a ella
 * (salida): en ese caso también cambia el inventario de la bodega. Si es falso, el huevo viene de
 * fuera (descarga de un carro, sobrante de la ruta) o sale hacia fuera (domicilios, ruta).
 */
public class MovimientoUbicacion {

    private final Long id;
    private final Long ubicacionId;
    private final LocalDate fecha;
    private final TipoMovimientoUbicacion tipo;
    private final TipoProducto tipoProducto;
    private final int cantidad;
    private final boolean conBodega;
    private final String descripcion;
    private final LocalDateTime registradoEn;

    public MovimientoUbicacion(
            Long id,
            Long ubicacionId,
            LocalDate fecha,
            TipoMovimientoUbicacion tipo,
            TipoProducto tipoProducto,
            int cantidad,
            boolean conBodega,
            String descripcion,
            LocalDateTime registradoEn) {
        this.id = id;
        this.ubicacionId = ubicacionId;
        this.fecha = fecha;
        this.tipo = tipo;
        this.tipoProducto = tipoProducto;
        this.cantidad = cantidad;
        this.conBodega = conBodega;
        this.descripcion = descripcion;
        this.registradoEn = registradoEn;
    }

    public static MovimientoUbicacion nuevo(
            Long ubicacionId,
            LocalDate fecha,
            TipoMovimientoUbicacion tipo,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            boolean conBodega,
            String descripcion) {
        if (tipo == null) {
            throw new VentaOperacionException("Indica si se deja o se saca huevo");
        }
        if (tipoProducto == null || !Ubicacion.TIPOS.contains(tipoProducto)) {
            throw new VentaOperacionException("Las ubicaciones guardan canastas enteras de EXTRA, AA, A o B");
        }
        String texto = descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
        return new MovimientoUbicacion(
                null,
                ubicacionId,
                fecha,
                tipo,
                tipoProducto,
                cantidad.getValor(),
                conBodega,
                texto,
                LocalDateTime.now());
    }

    public Long getId() {
        return id;
    }

    public Long getUbicacionId() {
        return ubicacionId;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public TipoMovimientoUbicacion getTipo() {
        return tipo;
    }

    public TipoProducto getTipoProducto() {
        return tipoProducto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public boolean isConBodega() {
        return conBodega;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public LocalDateTime getRegistradoEn() {
        return registradoEn;
    }
}
