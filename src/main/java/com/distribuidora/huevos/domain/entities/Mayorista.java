package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Cuenta especial de un mayorista: lleva huevo a precio acordado y tiene su propio saldo, separado
 * de los fiados de la bodega.
 *
 * <p>Saldo positivo: el mayorista debe. Saldo negativo: tiene saldo a favor (pagó por adelantado).
 */
public class Mayorista {

    private final Long id;
    private String nombre;
    private String notas;
    private boolean activo;
    private Dinero saldo;
    private final LocalDateTime creadoEn;

    public Mayorista(Long id, String nombre, String notas, boolean activo, Dinero saldo, LocalDateTime creadoEn) {
        this.id = id;
        this.nombre = nombre;
        this.notas = notas;
        this.activo = activo;
        this.saldo = saldo;
        this.creadoEn = creadoEn;
    }

    public static Mayorista nuevo(String nombre, String notas) {
        return new Mayorista(null, validarNombre(nombre), limpiar(notas), true, Dinero.cero(), LocalDateTime.now());
    }

    public void actualizar(String nombre, String notas) {
        this.nombre = validarNombre(nombre);
        this.notas = limpiar(notas);
    }

    /** Aplica un movimiento nuevo al saldo. Una cuenta desactivada no admite movimientos. */
    public void aplicar(MovimientoMayorista movimiento) {
        if (!activo) {
            throw new OperacionNoPermitidaException("El mayorista " + nombre + " está desactivado");
        }
        saldo = movimiento.getTipo().esCargo()
                ? saldo.sumar(movimiento.getMonto())
                : saldo.restar(movimiento.getMonto());
    }

    /** Deshace el efecto de un movimiento anulado. */
    public void revertir(MovimientoMayorista movimiento) {
        saldo = movimiento.getTipo().esCargo()
                ? saldo.restar(movimiento.getMonto())
                : saldo.sumar(movimiento.getMonto());
    }

    /** Solo se desactiva con la cuenta en cero, para que ninguna deuda desaparezca de la hoja. */
    public void desactivar() {
        if (saldo.getValor().compareTo(BigDecimal.ZERO) != 0) {
            throw new OperacionNoPermitidaException(
                    "No se puede desactivar a " + nombre + " mientras su saldo no esté en cero");
        }
        activo = false;
    }

    public void activar() {
        activo = true;
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new VentaOperacionException("El nombre del mayorista es obligatorio");
        }
        return nombre.trim();
    }

    private static String limpiar(String notas) {
        return notas == null || notas.isBlank() ? null : notas.trim();
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getNotas() {
        return notas;
    }

    public boolean isActivo() {
        return activo;
    }

    public Dinero getSaldo() {
        return saldo;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }
}
