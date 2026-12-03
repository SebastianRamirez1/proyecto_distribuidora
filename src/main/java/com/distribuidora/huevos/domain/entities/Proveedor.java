package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Proveedor al que la distribuidora le debe (carros de huevo, etc.). El saldo es lo que se le
 * debe: nunca es negativo, porque no se le paga más de lo que se le debe.
 */
public class Proveedor {

    private final Long id;
    private String nombre;
    private String notas;
    private boolean activo;
    private Dinero saldo;
    private final LocalDateTime creadoEn;

    public Proveedor(Long id, String nombre, String notas, boolean activo, Dinero saldo, LocalDateTime creadoEn) {
        this.id = id;
        this.nombre = nombre;
        this.notas = notas;
        this.activo = activo;
        this.saldo = saldo;
        this.creadoEn = creadoEn;
    }

    public static Proveedor nuevo(String nombre, String notas) {
        return new Proveedor(null, validarNombre(nombre), limpiar(notas), true, Dinero.cero(), LocalDateTime.now());
    }

    public void actualizar(String nombre, String notas) {
        this.nombre = validarNombre(nombre);
        this.notas = limpiar(notas);
    }

    /** Aplica un movimiento nuevo. Un proveedor desactivado no admite movimientos. */
    public void aplicar(MovimientoProveedor movimiento) {
        if (!activo) {
            throw new OperacionNoPermitidaException("El proveedor " + nombre + " está desactivado");
        }
        if (movimiento.getTipo().esCargo()) {
            saldo = saldo.sumar(movimiento.getMonto());
        } else {
            if (movimiento.getMonto().esMayorQue(saldo)) {
                throw new OperacionNoPermitidaException("El pago supera lo que se le debe a " + nombre);
            }
            saldo = saldo.restar(movimiento.getMonto());
        }
    }

    /**
     * Deshace un movimiento anulado. Anular un cargo que ya se pagó dejaría la deuda en negativo:
     * primero hay que anular el pago.
     */
    public void revertir(MovimientoProveedor movimiento) {
        if (movimiento.getTipo().esCargo()) {
            if (movimiento.getMonto().esMayorQue(saldo)) {
                throw new OperacionNoPermitidaException(
                        "Ese cargo ya se pagó en parte: anula primero el pago correspondiente");
            }
            saldo = saldo.restar(movimiento.getMonto());
        } else {
            saldo = saldo.sumar(movimiento.getMonto());
        }
    }

    /** Solo se desactiva sin deuda pendiente, para que ninguna deuda desaparezca de la hoja. */
    public void desactivar() {
        if (saldo.getValor().compareTo(BigDecimal.ZERO) != 0) {
            throw new OperacionNoPermitidaException(
                    "No se puede desactivar a " + nombre + " mientras se le deba dinero");
        }
        activo = false;
    }

    public void activar() {
        activo = true;
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new VentaOperacionException("El nombre del proveedor es obligatorio");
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
