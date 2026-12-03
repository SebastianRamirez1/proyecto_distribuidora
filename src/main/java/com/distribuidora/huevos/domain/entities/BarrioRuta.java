package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;

/**
 * Barrio de la ruta con su propio cuaderno de fiados. Se desactiva en vez de borrarse para que
 * los cierres antiguos conserven su nombre.
 */
public class BarrioRuta {

    private final Long id;
    private String nombre;
    private boolean activo;

    public BarrioRuta(Long id, String nombre, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.activo = activo;
    }

    public static BarrioRuta nuevo(String nombre) {
        return new BarrioRuta(null, validarNombre(nombre), true);
    }

    public void renombrar(String nombre) {
        this.nombre = validarNombre(nombre);
    }

    public void activar() {
        this.activo = true;
    }

    public void desactivar() {
        this.activo = false;
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new VentaOperacionException("El nombre del barrio es obligatorio");
        }
        String limpio = nombre.trim();
        if (limpio.length() > 100) {
            throw new VentaOperacionException("El nombre del barrio admite máximo 100 caracteres");
        }
        return limpio;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isActivo() {
        return activo;
    }
}
