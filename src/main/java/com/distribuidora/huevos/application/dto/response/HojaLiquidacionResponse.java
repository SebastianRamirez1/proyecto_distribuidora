package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.HojaLiquidacion;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.MotivoCambio;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.valueobjects.CuadreHoja;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
 *   <li>{@code anterior}: la última hoja guardada antes, para comparar. {@code diferencia}: cuánto
 *       cambió el total; {@code explicado}: lo que ya explica la app (retiros, gastos, ganancia en
 *       ventas a mayoristas); {@code sinExplicar}: el resto. {@code descuadre}: lo sin explicar
 *       pasa de {@code umbral} (la tolerancia). {@code pistas}: dónde buscar (conteo del
 *       inventario distinto de la app).
 *   <li>{@code revisar}: bloques guardados que quedaron desactualizados (inventario, banco): hay
 *       que volver a guardarlos.
 *   <li>{@code menudaEstimadaSugerida}: monedas de 200, 100 y 50 de la hoja anterior (con las que
 *       entraron o salieron hoy), para no contarlas cada día; nulo si no hay.
 *   <li>{@code monedas}: las que entraron (positivo) o salieron (negativo) hoy de cada renglón de la
 *       menuda; el banco ya las descuenta del efectivo.
 *   <li>{@code retiros}: lo que el dueño sacó ese día (del banco del día).
 *   <li>{@code diagnostico}: dónde buscar lo que no cuadra (huevo sin deuda, conteo, un registro
 *       repetido o con un cero de más, banco en negativo), del hallazgo de más peso al de menos.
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
        List<Explicacion> explicado,
        BigDecimal sinExplicar,
        List<Pista> pistas,
        boolean descuadre,
        BigDecimal umbral,
        BigDecimal regueroRuta,
        BigDecimal menudaEstimadaSugerida,
        Map<ConceptoHoja, BigDecimal> monedas,
        BigDecimal retiros,
        List<ConceptoHoja> revisar,
        List<Hallazgo> diagnostico) {

    public record Linea(ConceptoHoja concepto, boolean manual, BigDecimal monto) {}

    /** Efecto de un motivo en el total (negativo: lo baja). */
    public record Explicacion(MotivoCambio motivo, BigDecimal monto) {}

    /** Canastas contadas de más (positivo) o de menos (negativo) y su valor. */
    public record Pista(TipoProducto tipo, double canastas, BigDecimal valor) {}

    /** Montos de la hoja anterior por renglón, para ver qué renglón cambió. */
    public record Anterior(LocalDate fecha, BigDecimal total, Map<ConceptoHoja, BigDecimal> montos) {}

    /** Algo que explica (o señala) lo que no cuadra, su efecto en lo sin explicar y qué hacer. */
    public record Hallazgo(
            DiagnosticoHoja.Tipo tipo, DiagnosticoHoja.Donde donde, BigDecimal monto, String mensaje, String accion) {}

    public static HojaLiquidacionResponse de(
            HojaLiquidacion hoja,
            boolean guardada,
            boolean editable,
            boolean desactualizada,
            List<ConceptoHoja> pendientes,
            HojaLiquidacion anterior,
            BigDecimal regueroRuta,
            BigDecimal menudaEstimadaSugerida,
            Map<ConceptoHoja, Dinero> monedas,
            Dinero retiros,
            CuadreHoja cuadre,
            DiagnosticoHoja diagnostico,
            List<ConceptoHoja> revisar) {
        Dinero diferencia = anterior == null ? null : hoja.diferenciaCon(anterior);
        Dinero sinExplicar = diferencia == null ? null : cuadre.sinExplicar(diferencia);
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
                        : new Anterior(anterior.getFecha(), anterior.total().getValor(), valores(anterior.getMontos())),
                diferencia == null ? null : diferencia.getValor(),
                cuadre.explicado().entrySet().stream()
                        .filter(e -> e.getValue().getValor().signum() != 0)
                        .map(e -> new Explicacion(e.getKey(), e.getValue().getValor()))
                        .toList(),
                sinExplicar == null ? null : sinExplicar.getValor(),
                cuadre.pistas().stream()
                        .map(p -> new Pista(p.tipo(), p.canastas(), p.valor().getValor()))
                        .toList(),
                sinExplicar != null && CuadreHoja.descuadre(sinExplicar),
                CuadreHoja.TOLERANCIA.getValor(),
                regueroRuta,
                menudaEstimadaSugerida,
                valores(monedas),
                retiros.getValor(),
                revisar,
                diagnostico.hallazgos().stream()
                        .map(h -> new Hallazgo(h.tipo(), h.donde(), h.monto().getValor(), h.mensaje(), h.accion()))
                        .toList());
    }

    private static Map<ConceptoHoja, BigDecimal> valores(Map<ConceptoHoja, Dinero> montos) {
        return montos.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().getValor(),
                        (a, b) -> a,
                        () -> new EnumMap<>(ConceptoHoja.class)));
    }
}
