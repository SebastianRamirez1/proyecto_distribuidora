package com.distribuidora.huevos.domain.valueobjects;

import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.entities.Merma;
import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.enums.MotivoCambio;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMayorista;
import com.distribuidora.huevos.domain.enums.TipoMovimientoProveedor;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Explica la diferencia entre la hoja de hoy y la anterior. Lo esperado es lo que ya está registrado
 * en la app (retiros, gastos, ganancia en ventas a mayoristas, huevo fiado que llegó, huevo dañado o
 * repuesto y abonos a proveedores desde el banco; la deuda con proveedores va aparte, no en la hoja); lo que queda
 * sin explicar es el descuadre de verdad. Las pistas dicen dónde buscarlo.
 *
 * @param explicado efecto de cada motivo en el total (negativo: lo baja)
 * @param pistas tipos de huevo en los que el conteo no coincidió con la app
 */
public record CuadreHoja(Map<MotivoCambio, Dinero> explicado, List<Pista> pistas) {

    /** Hasta este monto sin explicar, hacia arriba o hacia abajo, se considera que la hoja cuadra. */
    public static final Dinero TOLERANCIA = Dinero.de(BigDecimal.valueOf(50_000));

    /**
     * Canastas de diferencia entre lo contado y la app (negativo: faltan) y su valor a precio de
     * liquidación.
     */
    public record Pista(TipoProducto tipo, double canastas, Dinero valor) {}

    public CuadreHoja {
        explicado = Collections.unmodifiableMap(new EnumMap<>(explicado));
        pistas = List.copyOf(pistas);
    }

    /**
     * @param retiros lo que el dueño sacó en el día
     * @param gastos gastos de la caja de la bodega en el día
     * @param movimientosMayoristas movimientos de mayoristas del día (solo cuentan las ventas)
     * @param movimientosProveedores movimientos de proveedores del día (cargos y pagos desde el banco)
     * @param mermas huevo dañado o repuesto por el proveedor en el día
     * @param inventario liquidación del inventario del día; sin ella no hay precio para la ganancia de
     *     mayoristas ni para el huevo dañado, ni pistas
     */
    public static CuadreHoja calcular(
            Dinero retiros,
            Dinero gastos,
            List<MovimientoMayorista> movimientosMayoristas,
            List<MovimientoProveedor> movimientosProveedores,
            List<Merma> mermas,
            LiquidacionInventario inventario) {
        Map<MotivoCambio, Dinero> explicado = new EnumMap<>(MotivoCambio.class);
        explicado.put(MotivoCambio.RETIROS, Dinero.cero().restar(retiros));
        explicado.put(MotivoCambio.GASTOS, Dinero.cero().restar(gastos));
        explicado.put(MotivoCambio.GANANCIA_MAYORISTAS, gananciaMayoristas(movimientosMayoristas, inventario));
        explicado.put(
                MotivoCambio.CARGOS_PROVEEDORES,
                movimientosProveedores.stream()
                        .filter(m -> m.getTipo() == TipoMovimientoProveedor.CARGO)
                        .map(MovimientoProveedor::getMonto)
                        .reduce(Dinero.cero(), Dinero::sumar));
        explicado.put(
                MotivoCambio.ABONOS_PROVEEDORES,
                Dinero.cero()
                        .restar(movimientosProveedores.stream()
                                .filter(m -> m.getTipo() == TipoMovimientoProveedor.PAGO && m.isDesdeBanco())
                                .map(MovimientoProveedor::getMonto)
                                .reduce(Dinero.cero(), Dinero::sumar)));
        explicado.put(MotivoCambio.MERMAS, mermas(mermas, inventario));
        return new CuadreHoja(explicado, inventario == null ? List.of() : pistas(inventario));
    }

    /** Suma de lo explicado: cuánto debía cambiar el total. */
    public Dinero esperado() {
        return explicado.values().stream().reduce(Dinero.cero(), Dinero::sumar);
    }

    /** Lo que cambió el total y no está explicado por nada registrado. */
    public Dinero sinExplicar(Dinero diferencia) {
        return diferencia.restar(esperado());
    }

    /** {@code true} si lo sin explicar pasa de la tolerancia, hacia arriba o hacia abajo. */
    public static boolean descuadre(Dinero sinExplicar) {
        return sinExplicar.getValor().abs().compareTo(TOLERANCIA.getValor()) > 0;
    }

    private static Dinero gananciaMayoristas(List<MovimientoMayorista> movimientos, LiquidacionInventario inventario) {
        if (inventario == null) {
            return Dinero.cero();
        }
        return movimientos.stream()
                .filter(m -> m.getTipo() == TipoMovimientoMayorista.VENTA)
                .map(m -> m.getMonto()
                        .restar(Dinero.de(inventario
                                .linea(m.getTipoProducto())
                                .precioBase()
                                .getValor()
                                .multiply(BigDecimal.valueOf(m.getCantidad())))))
                .reduce(Dinero.cero(), Dinero::sumar);
    }

    /** Valor a precio de liquidación del huevo que salió dañado (negativo) o que repuso el proveedor. */
    private static Dinero mermas(List<Merma> mermas, LiquidacionInventario inventario) {
        if (inventario == null) {
            return Dinero.cero();
        }
        return mermas.stream()
                .map(m -> Dinero.de(inventario
                        .linea(m.tipoLiquidado())
                        .precioBase()
                        .getValor()
                        .multiply(m.canastas())))
                .reduce(Dinero.cero(), Dinero::sumar);
    }

    private static List<Pista> pistas(LiquidacionInventario inventario) {
        return inventario.getLineas().stream()
                .filter(l -> l.diferencia() != null && l.diferencia() != 0)
                .map(l -> new Pista(
                        l.tipo(),
                        l.diferencia(),
                        Dinero.de(l.precioBase().getValor().multiply(BigDecimal.valueOf(l.diferencia())))))
                .toList();
    }
}
