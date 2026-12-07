package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.Precio;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

// Los campos de negocio son inmutables (final).
// Solo el estado de anulación es mutable (soft delete).
// El precioUnitario es calculado por el dominio antes de construir esta entidad.
// El costoUnitario refleja el precio de liquidación vigente al momento de la venta.
public final class Venta {

    private final Long id;
    private final Cliente cliente;
    private final TipoProducto tipoProducto;
    private final Cantidad cantidad;
    private final Precio precioUnitario;
    private final Precio costoUnitario;
    private final TipoPago tipoPago;
    private final LocalDateTime fecha;
    /** Ubicación de la que sale el huevo; null = bodega principal. */
    private final Long ubicacionId;

    // Soft delete — mutable post-construcción
    private boolean anulada;
    private LocalDateTime fechaAnulacion;

    /** Constructor para ventas nuevas (anulada = false por defecto). */
    public Venta(
            Long id,
            Cliente cliente,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            Precio precioUnitario,
            Precio costoUnitario,
            TipoPago tipoPago,
            LocalDateTime fecha) {
        this(id, cliente, tipoProducto, cantidad, precioUnitario, costoUnitario, tipoPago, fecha, null, false, null);
    }

    /** Venta nueva que sale de una ubicación (null = bodega principal). */
    public Venta(
            Long id,
            Cliente cliente,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            Precio precioUnitario,
            Precio costoUnitario,
            TipoPago tipoPago,
            LocalDateTime fecha,
            Long ubicacionId) {
        this(
                id,
                cliente,
                tipoProducto,
                cantidad,
                precioUnitario,
                costoUnitario,
                tipoPago,
                fecha,
                ubicacionId,
                false,
                null);
    }

    /** Constructor de reconstitución de ventas de la bodega principal. */
    public Venta(
            Long id,
            Cliente cliente,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            Precio precioUnitario,
            Precio costoUnitario,
            TipoPago tipoPago,
            LocalDateTime fecha,
            boolean anulada,
            LocalDateTime fechaAnulacion) {
        this(
                id,
                cliente,
                tipoProducto,
                cantidad,
                precioUnitario,
                costoUnitario,
                tipoPago,
                fecha,
                null,
                anulada,
                fechaAnulacion);
    }

    /** Constructor de reconstitución (usado al cargar desde BD). */
    public Venta(
            Long id,
            Cliente cliente,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            Precio precioUnitario,
            Precio costoUnitario,
            TipoPago tipoPago,
            LocalDateTime fecha,
            Long ubicacionId,
            boolean anulada,
            LocalDateTime fechaAnulacion) {
        Objects.requireNonNull(tipoProducto, "El tipo de producto no puede ser null");
        Objects.requireNonNull(cantidad, "La cantidad no puede ser null");
        Objects.requireNonNull(precioUnitario, "El precio unitario no puede ser null");
        Objects.requireNonNull(costoUnitario, "El costo unitario no puede ser null");
        Objects.requireNonNull(tipoPago, "El tipo de pago no puede ser null");
        Objects.requireNonNull(fecha, "La fecha de la venta no puede ser null");
        this.id = id;
        this.cliente = cliente;
        this.tipoProducto = tipoProducto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.costoUnitario = costoUnitario;
        this.tipoPago = tipoPago;
        this.fecha = fecha;
        this.ubicacionId = ubicacionId;
        this.anulada = anulada;
        this.fechaAnulacion = fechaAnulacion;
    }

    /** Marca esta venta como anulada (soft delete). */
    public void anular() {
        this.anulada = true;
        this.fechaAnulacion = LocalDateTime.now();
    }

    public Dinero calcularTotal() {
        Precio total = precioUnitario.multiplicar(cantidad.getValor());
        return Dinero.de(total.getValor());
    }

    /** Ganancia neta = (precioVenta - costoLiquidacion) × cantidad. Puede ser negativa. */
    public Dinero calcularGanancia() {
        BigDecimal gananciaUnitaria = precioUnitario.getValor().subtract(costoUnitario.getValor());
        return Dinero.de(gananciaUnitaria.multiply(BigDecimal.valueOf(cantidad.getValor())));
    }

    public Long getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public Long getUbicacionId() {
        return ubicacionId;
    }

    public TipoProducto getTipoProducto() {
        return tipoProducto;
    }

    public Cantidad getCantidad() {
        return cantidad;
    }

    public Precio getPrecioUnitario() {
        return precioUnitario;
    }

    public Precio getCostoUnitario() {
        return costoUnitario;
    }

    public TipoPago getTipoPago() {
        return tipoPago;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public boolean isAnulada() {
        return anulada;
    }

    public LocalDateTime getFechaAnulacion() {
        return fechaAnulacion;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Venta)) return false;
        Venta venta = (Venta) o;
        return Objects.equals(id, venta.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
