package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.valueobjects.LineaLiquidacion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Bloque de inventario de la hoja. {@code guardada}: ya se guardó para esa fecha (si no, es una
 * propuesta con el stock actual y los precios de la última liquidación). {@code editable}: la
 * jornada sigue abierta o en cierre. {@code desactualizada}: el stock cambió desde que se guardó; las
 * líneas muestran el stock actual y hay que volver a contar y guardar. {@code enCarro}: canastas que
 * pasan la noche en el carro, ya sumadas en {@code ubicaciones}.
 */
public record LiquidacionInventarioResponse(
        LocalDate fecha,
        boolean guardada,
        boolean editable,
        boolean desactualizada,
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
            int enCarro,
            double canastas,
            BigDecimal precioBase,
            BigDecimal valor) {}

    public record Excepcion(TipoProducto tipo, double cantidad, BigDecimal precio, BigDecimal valor) {}

    public static LiquidacionInventarioResponse de(
            LiquidacionInventario liq,
            boolean guardada,
            boolean editable,
            boolean desactualizada,
            Map<TipoProducto, Integer> enCarro) {
        List<Linea> lineas = LiquidacionInventario.TIPOS.stream()
                .map(tipo -> {
                    LineaLiquidacion l = liq.linea(tipo);
                    return new Linea(
                            tipo,
                            l.sistema(),
                            l.contado(),
                            l.diferencia(),
                            l.ubicaciones(),
                            enCarro.getOrDefault(tipo, 0),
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
                desactualizada,
                guardada ? liq.getGuardadaEn() : null,
                lineas,
                excepciones,
                liq.total().getValor());
    }
}
