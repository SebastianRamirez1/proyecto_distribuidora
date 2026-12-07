package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.OrigenRetiro;
import com.distribuidora.huevos.domain.exceptions.CantidadInvalidaException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Dinero que el dueño saca del negocio en una jornada, para él o para pagar otras cosas (arriendo,
 * una transferencia a alguien…). Sale del efectivo del día o del banco y resta en la hoja de banco.
 *
 * <p>No es un gasto de la operación: no cambia la ganancia. La hoja de liquidación lo tiene en
 * cuenta al comparar con el día anterior, para que un retiro no parezca un descuadre.
 */
public class Retiro {

    private final Long id;
    private final LocalDate fecha;
    private final OrigenRetiro origen;
    private final String concepto;
    private final Dinero monto;
    private final LocalDateTime registradoEn;

    public Retiro(
            Long id, LocalDate fecha, OrigenRetiro origen, String concepto, Dinero monto, LocalDateTime registradoEn) {
        this.id = id;
        this.fecha = fecha;
        this.origen = origen;
        this.concepto = concepto;
        this.monto = monto;
        this.registradoEn = registradoEn;
    }

    public static Retiro nuevo(LocalDate fecha, OrigenRetiro origen, String concepto, Dinero monto) {
        if (origen == null) {
            throw new CantidadInvalidaException("Indica si el dinero sale del efectivo o del banco");
        }
        if (concepto == null || concepto.isBlank()) {
            throw new CantidadInvalidaException("El concepto del retiro es obligatorio");
        }
        if (monto == null || monto.getValor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new CantidadInvalidaException("El monto del retiro debe ser mayor a cero");
        }
        return new Retiro(null, fecha, origen, concepto.trim(), monto, LocalDateTime.now());
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public OrigenRetiro getOrigen() {
        return origen;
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
