package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.ExcepcionPrecio;
import com.distribuidora.huevos.domain.valueobjects.LineaLiquidacion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Bloque de inventario de la hoja de liquidación de una jornada: cuántas canastas hay de cada tipo
 * (bodega + otras ubicaciones) y cuánto valen al precio de liquidación.
 *
 * <p>Igual que en el cuaderno: las canastas con precio especial (excepciones) se valoran a su
 * precio y el resto del mismo tipo al precio normal.
 */
public class LiquidacionInventario {

    /** Tipos que se liquidan: las medias canastas ya están sumadas como 0,5 en EXTRA y AA. */
    public static final Set<TipoProducto> TIPOS =
            EnumSet.of(TipoProducto.EXTRA, TipoProducto.AA, TipoProducto.A, TipoProducto.B);

    private final Long id;
    private final LocalDate fecha;
    private final List<LineaLiquidacion> lineas;
    private final List<ExcepcionPrecio> excepciones;
    private final LocalDateTime guardadaEn;

    public LiquidacionInventario(
            Long id,
            LocalDate fecha,
            List<LineaLiquidacion> lineas,
            List<ExcepcionPrecio> excepciones,
            LocalDateTime guardadaEn) {
        this.id = id;
        this.fecha = fecha;
        this.lineas = List.copyOf(lineas);
        this.excepciones = List.copyOf(excepciones);
        this.guardadaEn = guardadaEn;
    }

    /** Crea la liquidación validando las reglas del cuaderno. */
    public static LiquidacionInventario crear(
            Long id, LocalDate fecha, List<LineaLiquidacion> lineas, List<ExcepcionPrecio> excepciones) {
        validarLineas(lineas);
        LiquidacionInventario liq = new LiquidacionInventario(id, fecha, lineas, excepciones, LocalDateTime.now());
        liq.validarExcepciones();
        return liq;
    }

    public LineaLiquidacion linea(TipoProducto tipo) {
        return lineas.stream()
                .filter(l -> l.tipo() == tipo)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tipo no liquidable: " + tipo));
    }

    /** Canastas de un tipo con precio especial. */
    public double canastasConExcepcion(TipoProducto tipo) {
        return excepciones.stream()
                .filter(e -> e.tipo() == tipo)
                .mapToDouble(ExcepcionPrecio::cantidad)
                .sum();
    }

    /** Valor de un tipo: excepciones a su precio + el resto al precio normal. */
    public Dinero valor(TipoProducto tipo) {
        LineaLiquidacion linea = linea(tipo);
        double resto = linea.canastas() - canastasConExcepcion(tipo);
        Dinero normal = Dinero.de(linea.precioBase().getValor().multiply(BigDecimal.valueOf(resto)));
        return excepciones.stream()
                .filter(e -> e.tipo() == tipo)
                .map(ExcepcionPrecio::valor)
                .reduce(normal, Dinero::sumar);
    }

    /**
     * Mismo stock de la app y de las otras ubicaciones que {@code otra}, tipo por tipo. Si no, algo
     * se movió después de guardar y el conteo ya no corresponde.
     */
    public boolean mismoStock(LiquidacionInventario otra) {
        return TIPOS.stream()
                .allMatch(t -> Double.compare(linea(t).sistema(), otra.linea(t).sistema()) == 0
                        && linea(t).ubicaciones() == otra.linea(t).ubicaciones());
    }

    public Dinero total() {
        return TIPOS.stream().map(this::valor).reduce(Dinero.cero(), Dinero::sumar);
    }

    private static void validarLineas(List<LineaLiquidacion> lineas) {
        Set<TipoProducto> vistos = EnumSet.noneOf(TipoProducto.class);
        for (LineaLiquidacion l : lineas) {
            if (l.tipo() == null || !TIPOS.contains(l.tipo()) || !vistos.add(l.tipo())) {
                throw new CantidadInvalidaException("Cada tipo (EXTRA, AA, A, B) debe aparecer una sola vez");
            }
            if (l.contado() != null && (l.contado() < 0 || !esMultiploDeMedia(l.contado()))) {
                throw new CantidadInvalidaException(
                        "El conteo de " + l.tipo() + " debe ser cero o más, en canastas o medias canastas");
            }
            if (l.precioBase() == null || l.precioBase().getValor().signum() < 0) {
                throw new PrecioInvalidoException("El precio de liquidación de " + l.tipo() + " no puede ser negativo");
            }
        }
        if (!vistos.equals(TIPOS)) {
            throw new CantidadInvalidaException("Faltan tipos de huevo en la liquidación");
        }
    }

    private void validarExcepciones() {
        for (ExcepcionPrecio e : excepciones) {
            if (e.tipo() == null || !TIPOS.contains(e.tipo())) {
                throw new CantidadInvalidaException("Tipo de huevo inválido en un precio especial");
            }
            if (e.cantidad() <= 0 || !esMultiploDeMedia(e.cantidad())) {
                throw new CantidadInvalidaException("Las canastas con precio especial deben ser más de cero");
            }
            if (e.precio() == null || e.precio().getValor().signum() <= 0) {
                throw new PrecioInvalidoException("El precio especial debe ser mayor a cero");
            }
        }
        for (TipoProducto tipo : TIPOS) {
            double especiales = canastasConExcepcion(tipo);
            double disponibles = linea(tipo).canastas();
            if (especiales > disponibles) {
                throw new CantidadInvalidaException(String.format(
                        "Hay %s canastas de %s con precio especial pero solo %s en total",
                        fmt(especiales), tipo.name(), fmt(disponibles)));
            }
        }
    }

    private static boolean esMultiploDeMedia(double v) {
        return Math.abs(v * 2 - Math.rint(v * 2)) < 1e-9;
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public List<LineaLiquidacion> getLineas() {
        return lineas;
    }

    public List<ExcepcionPrecio> getExcepciones() {
        return excepciones;
    }

    public LocalDateTime getGuardadaEn() {
        return guardadaEn;
    }
}
