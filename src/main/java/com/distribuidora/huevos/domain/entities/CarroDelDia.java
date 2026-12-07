package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import java.util.List;

/**
 * Cargas y devoluciones del carro en una jornada. Lo vendido en la ruta es lo cargado menos lo
 * devuelto, por tipo; nunca se devuelve más de lo que se cargó ese día.
 */
public class CarroDelDia {

    private final List<MovimientoCarro> movimientos;

    public CarroDelDia(List<MovimientoCarro> movimientos) {
        this.movimientos = List.copyOf(movimientos);
    }

    public List<MovimientoCarro> getMovimientos() {
        return movimientos;
    }

    public int cargado(TipoProducto tipo) {
        return suma(tipo, true);
    }

    public int devuelto(TipoProducto tipo) {
        return suma(tipo, false);
    }

    public int vendido(TipoProducto tipo) {
        return cargado(tipo) - devuelto(tipo);
    }

    /** Una devolución no puede superar lo que queda en el carro de ese tipo. */
    public void validarDevolucion(TipoProducto tipo, int cantidad) {
        int enCarro = vendido(tipo);
        if (cantidad > enCarro) {
            throw new VentaOperacionException(String.format(
                    "No se pueden devolver %d canastas de %s: hoy se cargaron %d y ya se devolvieron %d",
                    cantidad, tipo.name(), cargado(tipo), devuelto(tipo)));
        }
    }

    /** Anular una carga no puede dejar devuelto más de lo cargado. */
    public void validarAnulacion(MovimientoCarro mov) {
        if (mov.esCarga() && cargado(mov.getTipoProducto()) - mov.getCantidad() < devuelto(mov.getTipoProducto())) {
            throw new OperacionNoPermitidaException(
                    "Esa carga ya tiene devoluciones: anula primero la devolución de " + mov.getTipoProducto());
        }
    }

    private int suma(TipoProducto tipo, boolean cargas) {
        return movimientos.stream()
                .filter(m -> m.esCarga() == cargas && m.getTipoProducto() == tipo)
                .mapToInt(MovimientoCarro::getCantidad)
                .sum();
    }
}
