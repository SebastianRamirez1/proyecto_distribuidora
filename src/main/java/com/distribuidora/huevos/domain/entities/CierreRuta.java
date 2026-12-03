package com.distribuidora.huevos.domain.entities;

import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.FiadoBarrio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lo que la ruta entrega cada noche. La ruta no usa la app: pasa los totales ya calculados en sus
 * cuadernos.
 *
 * <ul>
 *   <li>{@code fiados}: total acumulado del cuaderno de cada barrio.
 *   <li>{@code efectivo}: efectivo neto, ya sin gastos ni ganancia.
 *   <li>{@code transferencias}: pagos recibidos por transferencia (van al banco).
 *   <li>{@code reguero}: monedas sueltas para la devuelta.
 * </ul>
 */
public class CierreRuta {

    private final Long id;
    private final LocalDate fecha;
    private final List<FiadoBarrio> fiados;
    private final Dinero efectivo;
    private final Dinero transferencias;
    private final Dinero reguero;
    private final LocalDateTime guardadoEn;

    public CierreRuta(
            Long id,
            LocalDate fecha,
            List<FiadoBarrio> fiados,
            Dinero efectivo,
            Dinero transferencias,
            Dinero reguero,
            LocalDateTime guardadoEn) {
        this.id = id;
        this.fecha = fecha;
        this.fiados = List.copyOf(fiados);
        this.efectivo = efectivo;
        this.transferencias = transferencias;
        this.reguero = reguero;
        this.guardadoEn = guardadoEn;
    }

    /** Crea el cierre validando que no haya montos negativos ni barrios repetidos. */
    public static CierreRuta crear(
            Long id,
            LocalDate fecha,
            List<FiadoBarrio> fiados,
            Dinero efectivo,
            Dinero transferencias,
            Dinero reguero) {
        Set<Long> vistos = new HashSet<>();
        for (FiadoBarrio f : fiados) {
            if (f.barrioId() == null || !vistos.add(f.barrioId())) {
                throw new VentaOperacionException("Cada barrio debe aparecer una sola vez");
            }
            exigirNoNegativo(f.total(), "Los fiados de " + f.barrio());
        }
        exigirNoNegativo(efectivo, "El efectivo");
        exigirNoNegativo(transferencias, "Las transferencias");
        exigirNoNegativo(reguero, "El reguero");
        return new CierreRuta(id, fecha, fiados, efectivo, transferencias, reguero, LocalDateTime.now());
    }

    public Dinero totalFiados() {
        return fiados.stream().map(FiadoBarrio::total).reduce(Dinero.cero(), Dinero::sumar);
    }

    private static void exigirNoNegativo(Dinero monto, String que) {
        if (monto == null || monto.getValor().signum() < 0) {
            throw new PrecioInvalidoException(que + " no puede ser negativo");
        }
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public List<FiadoBarrio> getFiados() {
        return fiados;
    }

    public Dinero getEfectivo() {
        return efectivo;
    }

    public Dinero getTransferencias() {
        return transferencias;
    }

    public Dinero getReguero() {
        return reguero;
    }

    public LocalDateTime getGuardadoEn() {
        return guardadoEn;
    }
}
