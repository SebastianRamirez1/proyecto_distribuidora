package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.MotivoMerma;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Huevo dañado en una jornada (roto, podrido, cambiado a un cliente) o repuesto por el proveedor.
 * Mueve el inventario sin venta ni deuda, así que en la hoja de liquidación explica cuánto cambió su
 * valor.
 *
 * @param tipoProducto canastas enteras o medias (EXTRA_MEDIA, AA_MEDIA)
 * @param ubicacionId de dónde sale o a dónde entra; nulo = bodega principal
 * @param nota qué pasó o con quién; nula si no se escribió
 */
public record Merma(
        Long id,
        LocalDate fecha,
        TipoProducto tipoProducto,
        int cantidad,
        MotivoMerma motivo,
        Long ubicacionId,
        String nota,
        LocalDateTime registradaEn) {

    private static final BigDecimal MEDIA = new BigDecimal("0.5");

    public static Merma nueva(
            LocalDate fecha,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            MotivoMerma motivo,
            Long ubicacionId,
            String nota) {
        if (tipoProducto == null) {
            throw new CantidadInvalidaException("Indica el tipo de huevo");
        }
        if (motivo == null) {
            throw new CantidadInvalidaException("Indica qué pasó con el huevo");
        }
        String limpia = nota == null || nota.isBlank() ? null : nota.trim();
        return new Merma(
                null, fecha, tipoProducto, cantidad.getValor(), motivo, ubicacionId, limpia, LocalDateTime.now());
    }

    /** Canastas que entran (positivo) o salen (negativo) del inventario; cada media cuenta 0,5. */
    public BigDecimal canastas() {
        BigDecimal n = BigDecimal.valueOf(cantidad);
        BigDecimal enteras = esMedia() ? n.multiply(MEDIA) : n;
        return motivo.isEntra() ? enteras : enteras.negate();
    }

    /** Tipo con el que se liquida: las medias de EXTRA y AA van con su canasta entera. */
    public TipoProducto tipoLiquidado() {
        return switch (tipoProducto) {
            case EXTRA_MEDIA -> TipoProducto.EXTRA;
            case AA_MEDIA -> TipoProducto.AA;
            default -> tipoProducto;
        };
    }

    private boolean esMedia() {
        return tipoProducto != tipoLiquidado();
    }
}
