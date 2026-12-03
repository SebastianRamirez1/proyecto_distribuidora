package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoMovimientoProveedor;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Un movimiento de la deuda con un proveedor, fechado con la jornada en que se registró.
 *
 * <p>{@code desdeBanco} solo aplica a los pagos: si es verdadero, el pago se resta del banco del
 * día; si es falso se pagó con otro dinero y el banco no cambia.
 */
public class MovimientoProveedor {

    private final Long id;
    private final Long proveedorId;
    private final LocalDate fecha;
    private final TipoMovimientoProveedor tipo;
    private final Dinero monto;
    private final boolean desdeBanco;
    private final String descripcion;
    private final LocalDateTime registradoEn;

    public MovimientoProveedor(
            Long id,
            Long proveedorId,
            LocalDate fecha,
            TipoMovimientoProveedor tipo,
            Dinero monto,
            boolean desdeBanco,
            String descripcion,
            LocalDateTime registradoEn) {
        this.id = id;
        this.proveedorId = proveedorId;
        this.fecha = fecha;
        this.tipo = tipo;
        this.monto = monto;
        this.desdeBanco = desdeBanco;
        this.descripcion = descripcion;
        this.registradoEn = registradoEn;
    }

    public static MovimientoProveedor cargo(Long proveedorId, LocalDate fecha, Dinero monto, String descripcion) {
        return crear(proveedorId, fecha, TipoMovimientoProveedor.CARGO, monto, false, descripcion);
    }

    public static MovimientoProveedor pago(
            Long proveedorId, LocalDate fecha, Dinero monto, boolean desdeBanco, String descripcion) {
        return crear(proveedorId, fecha, TipoMovimientoProveedor.PAGO, monto, desdeBanco, descripcion);
    }

    public static MovimientoProveedor saldoInicial(Long proveedorId, LocalDate fecha, Dinero monto) {
        return crear(
                proveedorId, fecha, TipoMovimientoProveedor.SALDO_INICIAL, monto, false, "Deuda traída del cuaderno");
    }

    private static MovimientoProveedor crear(
            Long proveedorId,
            LocalDate fecha,
            TipoMovimientoProveedor tipo,
            Dinero monto,
            boolean desdeBanco,
            String descripcion) {
        if (monto == null || monto.getValor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new CantidadInvalidaException("El monto debe ser mayor a cero");
        }
        String texto = descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
        return new MovimientoProveedor(null, proveedorId, fecha, tipo, monto, desdeBanco, texto, LocalDateTime.now());
    }

    public Long getId() {
        return id;
    }

    public Long getProveedorId() {
        return proveedorId;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public TipoMovimientoProveedor getTipo() {
        return tipo;
    }

    public Dinero getMonto() {
        return monto;
    }

    public boolean isDesdeBanco() {
        return desdeBanco;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public LocalDateTime getRegistradoEn() {
        return registradoEn;
    }
}
