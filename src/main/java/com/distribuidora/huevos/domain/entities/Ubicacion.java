package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.StockInsuficienteException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.util.Set;

/**
 * Lugar fuera de la bodega principal donde se guarda huevo (minibodega, casa…). Lleva su propio
 * stock en canastas enteras por tipo.
 */
public class Ubicacion {

    public static final Set<TipoProducto> TIPOS =
            Set.of(TipoProducto.EXTRA, TipoProducto.AA, TipoProducto.A, TipoProducto.B);

    private final Long id;
    private String nombre;
    private boolean activa;
    private int stockExtra;
    private int stockAA;
    private int stockA;
    private int stockB;

    public Ubicacion(Long id, String nombre, boolean activa, int stockExtra, int stockAA, int stockA, int stockB) {
        this.id = id;
        this.nombre = nombre;
        this.activa = activa;
        this.stockExtra = stockExtra;
        this.stockAA = stockAA;
        this.stockA = stockA;
        this.stockB = stockB;
    }

    public static Ubicacion nueva(String nombre) {
        return new Ubicacion(null, validarNombre(nombre), true, 0, 0, 0, 0);
    }

    public void renombrar(String nombre) {
        this.nombre = validarNombre(nombre);
    }

    public int stock(TipoProducto tipo) {
        return switch (exigirTipo(tipo)) {
            case EXTRA -> stockExtra;
            case AA -> stockAA;
            case A -> stockA;
            default -> stockB;
        };
    }

    public int total() {
        return stockExtra + stockAA + stockA + stockB;
    }

    /** Deja canastas en la ubicación. */
    public void entrar(TipoProducto tipo, Cantidad cantidad) {
        exigirActiva();
        fijar(tipo, Math.addExact(stock(tipo), cantidad.getValor()));
    }

    /** Saca canastas de la ubicación; no puede sacar más de las que hay. */
    public void sacar(TipoProducto tipo, Cantidad cantidad) {
        exigirActiva();
        int disponible = stock(tipo);
        if (cantidad.getValor() > disponible) {
            throw new StockInsuficienteException(String.format(
                    "En %s solo hay %d canastas de %s, no se pueden sacar %d",
                    nombre, disponible, tipo.name(), cantidad.getValor()));
        }
        fijar(tipo, disponible - cantidad.getValor());
    }

    /** Solo se desactiva vacía, para que no quede huevo sin contar. */
    public void desactivar() {
        if (total() > 0) {
            throw new OperacionNoPermitidaException("No se puede desactivar " + nombre + " mientras tenga huevo");
        }
        activa = false;
    }

    public void activar() {
        activa = true;
    }

    private void fijar(TipoProducto tipo, int valor) {
        switch (tipo) {
            case EXTRA -> stockExtra = valor;
            case AA -> stockAA = valor;
            case A -> stockA = valor;
            default -> stockB = valor;
        }
    }

    private void exigirActiva() {
        if (!activa) {
            throw new OperacionNoPermitidaException("La ubicación " + nombre + " está desactivada");
        }
    }

    private static TipoProducto exigirTipo(TipoProducto tipo) {
        if (tipo == null || !TIPOS.contains(tipo)) {
            throw new VentaOperacionException("Las ubicaciones guardan canastas enteras de EXTRA, AA, A o B");
        }
        return tipo;
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new VentaOperacionException("El nombre de la ubicación es obligatorio");
        }
        return nombre.trim();
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public boolean isActiva() {
        return activa;
    }

    public int getStockExtra() {
        return stockExtra;
    }

    public int getStockAA() {
        return stockAA;
    }

    public int getStockA() {
        return stockA;
    }

    public int getStockB() {
        return stockB;
    }
}
