package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoMovimientoCarro;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Canastas que se cargan al carro de la ruta o que vuelven de él, fechadas con la jornada.
 *
 * <p>{@code ubicacionId} es de dónde sale la carga o a dónde vuelve la devolución; null = bodega
 * principal. El carro no guarda huevo de un día para otro: lo que no vuelve se vendió en la ruta.
 */
public class MovimientoCarro {

    private final Long id;
    private final LocalDate fecha;
    private final TipoMovimientoCarro tipo;
    private final Long ubicacionId;
    private final TipoProducto tipoProducto;
    private final int cantidad;
    private final LocalDateTime registradoEn;

    public MovimientoCarro(
            Long id,
            LocalDate fecha,
            TipoMovimientoCarro tipo,
            Long ubicacionId,
            TipoProducto tipoProducto,
            int cantidad,
            LocalDateTime registradoEn) {
        this.id = id;
        this.fecha = fecha;
        this.tipo = tipo;
        this.ubicacionId = ubicacionId;
        this.tipoProducto = tipoProducto;
        this.cantidad = cantidad;
        this.registradoEn = registradoEn;
    }

    public static MovimientoCarro nuevo(
            LocalDate fecha, TipoMovimientoCarro tipo, Long ubicacionId, TipoProducto tipoProducto, Cantidad cantidad) {
        if (tipo == null) {
            throw new VentaOperacionException("Indica si es una carga o una devolución del carro");
        }
        if (tipoProducto == null || !Ubicacion.TIPOS.contains(tipoProducto)) {
            throw new VentaOperacionException("Al carro se cargan canastas enteras de EXTRA, AA, A o B");
        }
        return new MovimientoCarro(
                null, fecha, tipo, ubicacionId, tipoProducto, cantidad.getValor(), LocalDateTime.now());
    }

    public boolean esCarga() {
        return tipo == TipoMovimientoCarro.CARGA;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public TipoMovimientoCarro getTipo() {
        return tipo;
    }

    public Long getUbicacionId() {
        return ubicacionId;
    }

    public TipoProducto getTipoProducto() {
        return tipoProducto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public LocalDateTime getRegistradoEn() {
        return registradoEn;
    }
}
