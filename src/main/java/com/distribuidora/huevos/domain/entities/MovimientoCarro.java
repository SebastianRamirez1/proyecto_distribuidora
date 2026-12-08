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
 * principal.
 *
 * <p>{@code paraSiguiente}: el huevo queda en el carro para la ruta del día siguiente. Una carga
 * para mañana sale del origen hoy (se carga la noche anterior); una devolución para mañana es el
 * sobrante que no se baja del carro (no toca ninguna bodega). Lo demás que no vuelve se vendió.
 */
public class MovimientoCarro {

    private final Long id;
    private final LocalDate fecha;
    private final TipoMovimientoCarro tipo;
    private final Long ubicacionId;
    private final TipoProducto tipoProducto;
    private final int cantidad;
    private final boolean paraSiguiente;
    private final LocalDateTime registradoEn;

    public MovimientoCarro(
            Long id,
            LocalDate fecha,
            TipoMovimientoCarro tipo,
            Long ubicacionId,
            TipoProducto tipoProducto,
            int cantidad,
            boolean paraSiguiente,
            LocalDateTime registradoEn) {
        this.id = id;
        this.fecha = fecha;
        this.tipo = tipo;
        this.ubicacionId = ubicacionId;
        this.tipoProducto = tipoProducto;
        this.cantidad = cantidad;
        this.paraSiguiente = paraSiguiente;
        this.registradoEn = registradoEn;
    }

    public static MovimientoCarro nuevo(
            LocalDate fecha,
            TipoMovimientoCarro tipo,
            Long ubicacionId,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            boolean paraSiguiente) {
        if (tipo == null) {
            throw new VentaOperacionException("Indica si es una carga o una devolución del carro");
        }
        if (tipoProducto == null || !Ubicacion.TIPOS.contains(tipoProducto)) {
            throw new VentaOperacionException("Al carro se cargan canastas enteras de EXTRA, AA, A o B");
        }
        if (tipo == TipoMovimientoCarro.DEVOLUCION && paraSiguiente && ubicacionId != null) {
            throw new VentaOperacionException("El sobrante que se queda en el carro no va a ninguna bodega");
        }
        return new MovimientoCarro(
                null, fecha, tipo, ubicacionId, tipoProducto, cantidad.getValor(), paraSiguiente, LocalDateTime.now());
    }

    public boolean esCarga() {
        return tipo == TipoMovimientoCarro.CARGA;
    }

    /** Mueve huevo de una bodega: todo menos el sobrante que se queda en el carro. */
    public boolean tocaBodega() {
        return esCarga() || !paraSiguiente;
    }

    public boolean isParaSiguiente() {
        return paraSiguiente;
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
