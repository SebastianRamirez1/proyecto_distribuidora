package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Gasto pagado con el efectivo de la bodega durante una jornada (bolsas, comida, transporte…).
 *
 * <p>Se registra con la fecha de la jornada, igual que ventas y abonos, y al liquidar se resta del
 * efectivo de la bodega.
 */
public class Gasto {

    private final Long id;
    private final LocalDate fecha;
    private final String concepto;
    private final Dinero monto;
    private final LocalDateTime registradoEn;

    public Gasto(Long id, LocalDate fecha, String concepto, Dinero monto, LocalDateTime registradoEn) {
        this.id = id;
        this.fecha = fecha;
        this.concepto = concepto;
        this.monto = monto;
        this.registradoEn = registradoEn;
    }

    /** Factory para un gasto nuevo de la jornada con la fecha indicada. */
    public static Gasto nuevo(LocalDate fecha, String concepto, Dinero monto) {
        if (concepto == null || concepto.isBlank()) {
            throw new CantidadInvalidaException("El concepto del gasto es obligatorio");
        }
        if (monto == null || monto.getValor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new CantidadInvalidaException("El monto del gasto debe ser mayor a cero");
        }
        return new Gasto(null, fecha, concepto.trim(), monto, LocalDateTime.now());
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public String getConcepto() {
        return concepto;
    }

    public Dinero getMonto() {
        return monto;
    }

    public LocalDateTime getRegistradoEn() {
        return registradoEn;
    }
}
