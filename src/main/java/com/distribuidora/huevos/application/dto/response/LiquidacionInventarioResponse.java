package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.valueobjects.LineaLiquidacion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Bloque de inventario de la hoja. {@code guardada}: ya se guardó para esa fecha (si no, es una
 * propuesta con el stock actual y los precios de la última liquidación). {@code editable}: la
 * jornada sigue abierta o en cierre.
 */
public record LiquidacionInventarioResponse(
        LocalDate fecha,
        boolean guardada,
        boolean editable,
        LocalDateTime guardadaEn,
        List<Linea> lineas,
        List<Excepcion> excepciones,
        BigDecimal total) {

    public record Linea(
            TipoProducto tipo,
            double sistema,
            Double contado,
            Double diferencia,
            int ubicaciones,
            double canastas,
            BigDecimal precioBase,
            BigDecimal valor) {}

    public record Excepcion(TipoProducto tipo, double cantidad, BigDecimal precio, BigDecimal valor) {}

    public static LiquidacionInventarioResponse de(LiquidacionInventario liq, boolean guardada, boolean editable) {
        List<Linea> lineas = LiquidacionInventario.TIPOS.stream()
                .map(tipo -> {
                    LineaLiquidacion l = liq.linea(tipo);
                    return new Linea(
                            tipo,
                            l.sistema(),
                            l.contado(),
                            l.diferencia(),
                            l.ubicaciones(),
                            l.canastas(),
                            l.precioBase().getValor(),
                            liq.valor(tipo).getValor());
                })
                .toList();
        List<Excepcion> excepciones = liq.getExcepciones().stream()
                .map(e -> new Excepcion(
                        e.tipo(), e.cantidad(), e.precio().getValor(), e.valor().getValor()))
                .toList();
        return new LiquidacionInventarioResponse(
                liq.getFecha(),
                guardada,
                editable,
                guardada ? liq.getGuardadaEn() : null,
                lineas,
                excepciones,
                liq.total().getValor());
    }
}
