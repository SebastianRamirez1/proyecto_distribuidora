package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.ConceptoBanco;
import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Hoja de banco de una jornada: parte del saldo del día anterior, suma lo que entra (efectivo sin
 * ganancias y transferencias) y resta lo que sale (pagos a proveedores desde el banco). El saldo
 * final es el saldo anterior del día siguiente.
 */
public class BancoDia {

    private final Long id;
    private final LocalDate fecha;
    private final Dinero saldoAnterior;
    private final Map<ConceptoBanco, Dinero> montos;
    private final LocalDateTime guardadoEn;

    public BancoDia(
            Long id,
            LocalDate fecha,
            Dinero saldoAnterior,
            Map<ConceptoBanco, Dinero> montos,
            LocalDateTime guardadoEn) {
        this.id = id;
        this.fecha = fecha;
        this.saldoAnterior = saldoAnterior;
        EnumMap<ConceptoBanco, Dinero> copia = new EnumMap<>(ConceptoBanco.class);
        for (ConceptoBanco c : ConceptoBanco.values()) {
            copia.put(c, montos.getOrDefault(c, Dinero.cero()));
        }
        this.montos = Collections.unmodifiableMap(copia);
        this.guardadoEn = guardadoEn;
    }

    /**
     * Crea la hoja del día. El saldo anterior puede quedar negativo si el día anterior salió más de
     * lo que había (un error de registro): así se ve y se puede corregir sin bloquear el día.
     */
    public static BancoDia crear(Long id, LocalDate fecha, Dinero saldoAnterior, Map<ConceptoBanco, Dinero> montos) {
        if (saldoAnterior == null) {
            throw new PrecioInvalidoException("Falta el saldo anterior del banco");
        }
        return new BancoDia(id, fecha, saldoAnterior, montos, LocalDateTime.now());
    }

    public Dinero monto(ConceptoBanco concepto) {
        return montos.get(concepto);
    }

    public Dinero saldoFinal() {
        Dinero saldo = saldoAnterior;
        for (Map.Entry<ConceptoBanco, Dinero> e : montos.entrySet()) {
            saldo = e.getKey().isSuma() ? saldo.sumar(e.getValue()) : saldo.restar(e.getValue());
        }
        return saldo;
    }

    /** Mismos montos y saldo anterior (para saber si lo guardado quedó desactualizado). */
    public boolean mismosValores(BancoDia otro) {
        if (saldoAnterior.getValor().compareTo(otro.saldoAnterior.getValor()) != 0) {
            return false;
        }
        for (ConceptoBanco c : ConceptoBanco.values()) {
            if (monto(c).getValor().compareTo(otro.monto(c).getValor()) != 0) {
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

    public Dinero getSaldoAnterior() {
        return saldoAnterior;
    }

    public Map<ConceptoBanco, Dinero> getMontos() {
        return montos;
    }

    public LocalDateTime getGuardadoEn() {
        return guardadoEn;
    }
}
