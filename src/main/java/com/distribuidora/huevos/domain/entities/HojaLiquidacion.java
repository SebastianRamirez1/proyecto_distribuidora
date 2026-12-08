package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Hoja de liquidación de una jornada: suma fiados, inventario, menuda, mayoristas y banco. El total
 * debe cuadrar con el del día anterior: la ganancia diaria es pequeña, así que una diferencia
 * grande indica un error de registro o de conteo que hay que revisar.
 */
public class HojaLiquidacion {

    /** Por encima de esta diferencia con la hoja anterior, la app avisa que no cuadra. */
    public static final Dinero UMBRAL_DESCUADRE = Dinero.de(BigDecimal.valueOf(500_000));

    private final Long id;
    private final LocalDate fecha;
    private final Map<ConceptoHoja, Dinero> montos;
    /** Renglones que trae la hoja. Una hoja guardada antes de existir un renglón no lo tiene. */
    private final Set<ConceptoHoja> renglones;

    private final LocalDateTime guardadaEn;

    public HojaLiquidacion(Long id, LocalDate fecha, Map<ConceptoHoja, Dinero> montos, LocalDateTime guardadaEn) {
        this.id = id;
        this.fecha = fecha;
        EnumMap<ConceptoHoja, Dinero> copia = new EnumMap<>(ConceptoHoja.class);
        for (ConceptoHoja c : ConceptoHoja.values()) {
            copia.put(c, montos.getOrDefault(c, Dinero.cero()));
        }
        this.montos = Collections.unmodifiableMap(copia);
        this.renglones = montos.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(EnumSet.copyOf(montos.keySet()));
        this.guardadaEn = guardadaEn;
    }

    /**
     * Crea la hoja del día. La menuda (C y R) es obligatoria y no puede ser negativa. Los demás
     * renglones vienen de la app y pueden ser negativos (un banco en rojo o un mayorista con saldo a
     * favor): así se ven en el total.
     */
    public static HojaLiquidacion crear(Long id, LocalDate fecha, Map<ConceptoHoja, Dinero> montos) {
        for (ConceptoHoja c : ConceptoHoja.values()) {
            Dinero monto = montos.get(c);
            if (c.isManual() && monto == null) {
                throw new PrecioInvalidoException("Falta la menuda: escribe C y R aunque sean cero");
            }
            if (c.isManual() && monto.getValor().signum() < 0) {
                throw new PrecioInvalidoException("La menuda no puede ser negativa");
            }
        }
        return new HojaLiquidacion(id, fecha, montos, LocalDateTime.now());
    }

    public Dinero monto(ConceptoHoja concepto) {
        return montos.get(concepto);
    }

    public Dinero total() {
        return montos.values().stream().reduce(Dinero.cero(), Dinero::sumar);
    }

    /**
     * Diferencia con el total de la hoja anterior (positiva: hoy hay más). Solo cuenta los renglones
     * que también tenía la anterior: un renglón nuevo en la app no es un descuadre el día en que
     * aparece.
     */
    public Dinero diferenciaCon(HojaLiquidacion anterior) {
        return totalComparableCon(anterior).restar(anterior.total());
    }

    /** Total de hoy solo con los renglones que también tenía {@code anterior}. */
    public Dinero totalComparableCon(HojaLiquidacion anterior) {
        return montos.entrySet().stream()
                .filter(e -> anterior.renglones.contains(e.getKey()))
                .map(Map.Entry::getValue)
                .reduce(Dinero.cero(), Dinero::sumar);
    }

    /**
     * Diferencia con la hoja anterior sin contar los retiros del día: el dinero que el dueño sacó
     * baja el total pero no es un descuadre.
     */
    public Dinero diferenciaCon(HojaLiquidacion anterior, Dinero retiros) {
        return diferenciaCon(anterior).sumar(retiros);
    }

    /** {@code true} si la diferencia, hacia arriba o hacia abajo, pasa del umbral. */
    public static boolean descuadreGrande(Dinero diferencia) {
        return diferencia.getValor().abs().compareTo(UMBRAL_DESCUADRE.getValor()) > 0;
    }

    /**
     * Mismos renglones automáticos que {@code otra} (para saber si lo guardado quedó desactualizado
     * porque se registró o corrigió algo después). La menuda no cuenta: la escribe el usuario.
     */
    public boolean mismosAutomaticos(HojaLiquidacion otra) {
        for (ConceptoHoja c : ConceptoHoja.values()) {
            if (!c.isManual() && monto(c).getValor().compareTo(otra.monto(c).getValor()) != 0) {
                return false;
            }
        }
        return true;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public Map<ConceptoHoja, Dinero> getMontos() {
        return montos;
    }

    public Set<ConceptoHoja> getRenglones() {
        return renglones;
    }

    public LocalDateTime getGuardadaEn() {
        return guardadaEn;
    }
}
