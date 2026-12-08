package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import java.util.List;

/**
 * El carro de la ruta en una jornada.
 *
 * <ul>
 *   <li>Empieza con lo que quedó en el carro para hoy (cargas y sobrante «para mañana» del día de
 *       ruta anterior).
 *   <li>Cargado = eso + las cargas de hoy para hoy. Devuelto = todas las devoluciones de hoy (también
 *       el sobrante que se queda en el carro). Vendido en ruta = cargado − devuelto.
 *   <li>Para mañana = cargas para mañana + sobrante que se queda: es el huevo que pasa la noche en el
 *       carro y cuenta en el inventario de hoy.
 * </ul>
 */
public class CarroDelDia {

    private final List<MovimientoCarro> inicio;
    private final List<MovimientoCarro> movimientos;

    /**
     * @param inicio movimientos «para mañana» del día de ruta anterior
     * @param movimientos movimientos de hoy
     */
    public CarroDelDia(List<MovimientoCarro> inicio, List<MovimientoCarro> movimientos) {
        this.inicio = List.copyOf(inicio);
        this.movimientos = List.copyOf(movimientos);
    }

    public CarroDelDia(List<MovimientoCarro> movimientos) {
        this(List.of(), movimientos);
    }

    public List<MovimientoCarro> getMovimientos() {
        return movimientos;
    }

    /** Lo que venía en el carro del día anterior. */
    public int deAyer(TipoProducto tipo) {
        return suma(inicio, tipo, m -> true);
    }

    public int cargado(TipoProducto tipo) {
        return deAyer(tipo) + suma(movimientos, tipo, m -> m.esCarga() && !m.isParaSiguiente());
    }

    public int devuelto(TipoProducto tipo) {
        return suma(movimientos, tipo, m -> !m.esCarga());
    }

    public int vendido(TipoProducto tipo) {
        return cargado(tipo) - devuelto(tipo);
    }

    /** Huevo que pasa la noche en el carro para la ruta de mañana. */
    public int paraManana(TipoProducto tipo) {
        return suma(movimientos, tipo, MovimientoCarro::isParaSiguiente);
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

    /** Anular una carga de hoy no puede dejar devuelto más de lo cargado. */
    public void validarAnulacion(MovimientoCarro mov) {
        if (mov.esCarga()
                && !mov.isParaSiguiente()
                && cargado(mov.getTipoProducto()) - mov.getCantidad() < devuelto(mov.getTipoProducto())) {
            throw new OperacionNoPermitidaException(
                    "Esa carga ya tiene devoluciones: anula primero la devolución de " + mov.getTipoProducto());
        }
    }

    private static int suma(
            List<MovimientoCarro> lista, TipoProducto tipo, java.util.function.Predicate<MovimientoCarro> filtro) {
        return lista.stream()
                .filter(m -> m.getTipoProducto() == tipo && filtro.test(m))
                .mapToInt(MovimientoCarro::getCantidad)
                .sum();
    }
}
