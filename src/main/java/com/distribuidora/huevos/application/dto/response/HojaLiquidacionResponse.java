package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.HojaLiquidacion;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Hoja de liquidación del día.
 *
 * <ul>
 *   <li>{@code guardada}: ya se guardó (si no, es el cálculo con los datos de ahora y la menuda en
 *       cero).
 *   <li>{@code editable}: la jornada sigue abierta o en cierre.
 *   <li>{@code desactualizada}: lo guardado ya no coincide con los datos actuales; hay que volver a
 *       guardar.
 *   <li>{@code pendientes}: bloques del día que aún no se guardaron (inventario, ruta, banco). Sin
 *       ellos la hoja no se puede guardar.
 *   <li>{@code anterior}: la última hoja guardada antes, para comparar; {@code descuadre}: la
 *       diferencia pasa de {@code umbral}.
 *   <li>{@code revisar}: bloques guardados que quedaron desactualizados (inventario, banco): hay
 *       que volver a guardarlos.
 *   <li>{@code retiros}: lo que el dueño sacó ese día (del banco del día). Baja el total, así que se
 *       suma de vuelta al comparar con la hoja anterior.
 * </ul>
 */
public record HojaLiquidacionResponse(
        LocalDate fecha,
        boolean guardada,
        boolean editable,
        boolean desactualizada,
        LocalDateTime guardadaEn,
        List<Linea> lineas,
        BigDecimal total,
        List<ConceptoHoja> pendientes,
        Anterior anterior,
        BigDecimal diferencia,
        boolean descuadre,
        BigDecimal umbral,
        BigDecimal regueroRuta,
        BigDecimal retiros,
        List<ConceptoHoja> revisar) {

    public record Linea(ConceptoHoja concepto, boolean manual, BigDecimal monto) {}

    /** {@code renglones}: los que tenía esa hoja; solo esos cuentan al comparar con ella. */
    public record Anterior(LocalDate fecha, BigDecimal total, List<ConceptoHoja> renglones) {}

    public static HojaLiquidacionResponse de(
            HojaLiquidacion hoja,
            boolean guardada,
            boolean editable,
            boolean desactualizada,
            List<ConceptoHoja> pendientes,
            HojaLiquidacion anterior,
            BigDecimal regueroRuta,
            Dinero retiros,
            List<ConceptoHoja> revisar) {
        Dinero diferencia = anterior == null ? null : hoja.diferenciaCon(anterior, retiros);
        return new HojaLiquidacionResponse(
                hoja.getFecha(),
                guardada,
                editable,
                desactualizada,
                guardada ? hoja.getGuardadaEn() : null,
                Arrays.stream(ConceptoHoja.values())
                        .map(c -> new Linea(c, c.isManual(), hoja.monto(c).getValor()))
                        .toList(),
                hoja.total().getValor(),
                pendientes,
                anterior == null
                        ? null
                        : new Anterior(
                                anterior.getFecha(),
                                anterior.total().getValor(),
                                Arrays.stream(ConceptoHoja.values())
                                        .filter(anterior.getRenglones()::contains)
                                        .toList()),
                diferencia == null ? null : diferencia.getValor(),
                diferencia != null && HojaLiquidacion.descuadreGrande(diferencia),
                HojaLiquidacion.UMBRAL_DESCUADRE.getValor(),
                regueroRuta,
                retiros.getValor(),
                revisar);
    }
}
