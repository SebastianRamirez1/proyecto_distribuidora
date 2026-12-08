package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoMovimientoMayorista;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

/** Un movimiento de la cuenta de un mayorista, fechado con la jornada en que se registró. */
public class MovimientoMayorista {

    /** Los mayoristas llevan canastas enteras. */
    public static final Set<TipoProducto> TIPOS_PERMITIDOS =
            Set.of(TipoProducto.EXTRA, TipoProducto.AA, TipoProducto.A, TipoProducto.B);

    private final Long id;
    private final Long mayoristaId;
    private final LocalDate fecha;
    private final TipoMovimientoMayorista tipo;
    private final TipoProducto tipoProducto;
    private final Integer cantidad;
    private final Dinero precioUnitario;
    private final Dinero monto;
    private final TipoPago medioPago;
    private final String descripcion;
    /** Ventas: ubicación de la que sale el huevo; null = bodega principal. */
    private final Long ubicacionId;

    private final LocalDateTime registradoEn;

    public MovimientoMayorista(
            Long id,
            Long mayoristaId,
            LocalDate fecha,
            TipoMovimientoMayorista tipo,
            TipoProducto tipoProducto,
            Integer cantidad,
            Dinero precioUnitario,
            Dinero monto,
            TipoPago medioPago,
            String descripcion,
            LocalDateTime registradoEn) {
        this(
                id,
                mayoristaId,
                fecha,
                tipo,
                tipoProducto,
                cantidad,
                precioUnitario,
                monto,
                medioPago,
                descripcion,
                null,
                registradoEn);
    }

    public MovimientoMayorista(
            Long id,
            Long mayoristaId,
            LocalDate fecha,
            TipoMovimientoMayorista tipo,
            TipoProducto tipoProducto,
            Integer cantidad,
            Dinero precioUnitario,
            Dinero monto,
            TipoPago medioPago,
            String descripcion,
            Long ubicacionId,
            LocalDateTime registradoEn) {
        this.id = id;
        this.mayoristaId = mayoristaId;
        this.fecha = fecha;
        this.tipo = tipo;
        this.tipoProducto = tipoProducto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.monto = monto;
        this.medioPago = medioPago;
        this.descripcion = descripcion;
        this.ubicacionId = ubicacionId;
        this.registradoEn = registradoEn;
    }

    /** Venta a precio especial: monto = canastas × precio acordado. */
    public static MovimientoMayorista venta(
            Long mayoristaId, LocalDate fecha, TipoProducto tipoProducto, Cantidad cantidad, Dinero precioUnitario) {
        return venta(mayoristaId, fecha, tipoProducto, cantidad, precioUnitario, null);
    }

    /** Venta que sale de una ubicación (null = bodega principal). */
    public static MovimientoMayorista venta(
            Long mayoristaId,
            LocalDate fecha,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            Dinero precioUnitario,
            Long ubicacionId) {
        if (tipoProducto == null || !TIPOS_PERMITIDOS.contains(tipoProducto)) {
            throw new VentaOperacionException("A los mayoristas solo se venden canastas enteras de EXTRA, AA, A o B");
        }
        if (!esPositivo(precioUnitario)) {
            throw new PrecioInvalidoException("El precio por canasta debe ser mayor a cero");
        }
        Dinero monto = Dinero.de(precioUnitario.getValor().multiply(BigDecimal.valueOf(cantidad.getValor())));
        return new MovimientoMayorista(
                null,
                mayoristaId,
                fecha,
                TipoMovimientoMayorista.VENTA,
                tipoProducto,
                cantidad.getValor(),
                precioUnitario,
                monto,
                null,
                null,
                ubicacionId,
                LocalDateTime.now());
    }

    public static MovimientoMayorista abono(
            Long mayoristaId, LocalDate fecha, Dinero monto, TipoPago medioPago, String descripcion) {
        if (medioPago != TipoPago.EFECTIVO && medioPago != TipoPago.TRANSFERENCIA) {
            throw new VentaOperacionException("El abono debe ser en efectivo o por transferencia");
        }
        if (!esPositivo(monto)) {
            throw new CantidadInvalidaException("El monto del abono debe ser mayor a cero");
        }
        return new MovimientoMayorista(
                null,
                mayoristaId,
                fecha,
                TipoMovimientoMayorista.ABONO,
                null,
                null,
                null,
                monto,
                medioPago,
                limpiar(descripcion),
                LocalDateTime.now());
    }

    public static MovimientoMayorista saldoInicial(Long mayoristaId, LocalDate fecha, Dinero monto) {
        if (!esPositivo(monto)) {
            throw new CantidadInvalidaException("El saldo inicial debe ser mayor a cero");
        }
        return new MovimientoMayorista(
                null,
                mayoristaId,
                fecha,
                TipoMovimientoMayorista.SALDO_INICIAL,
                null,
                null,
                null,
                monto,
                null,
                "Saldo traído del cuaderno",
                LocalDateTime.now());
    }

    private static boolean esPositivo(Dinero valor) {
        return valor != null && valor.getValor().compareTo(BigDecimal.ZERO) > 0;
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    public Long getId() {
        return id;
    }

    public Long getMayoristaId() {
        return mayoristaId;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public TipoMovimientoMayorista getTipo() {
        return tipo;
    }

    public TipoProducto getTipoProducto() {
        return tipoProducto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public Dinero getPrecioUnitario() {
        return precioUnitario;
    }

    public Dinero getMonto() {
        return monto;
    }

    public TipoPago getMedioPago() {
        return medioPago;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Long getUbicacionId() {
        return ubicacionId;
    }

    public LocalDateTime getRegistradoEn() {
        return registradoEn;
    }
}
