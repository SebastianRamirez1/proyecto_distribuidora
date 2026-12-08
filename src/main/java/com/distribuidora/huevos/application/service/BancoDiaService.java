package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarBancoDiaCommand;
import com.distribuidora.huevos.application.dto.response.BancoDiaResponse;
import com.distribuidora.huevos.application.dto.response.ReporteCajaResponse;
import com.distribuidora.huevos.domain.entities.BancoDia;
import com.distribuidora.huevos.domain.entities.CierreRuta;
import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.entities.Proveedor;
import com.distribuidora.huevos.domain.entities.Retiro;
import com.distribuidora.huevos.domain.enums.ConceptoBanco;
import com.distribuidora.huevos.domain.enums.OrigenRetiro;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMayorista;
import com.distribuidora.huevos.domain.enums.TipoMovimientoProveedor;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.BancoDiaRepository;
import com.distribuidora.huevos.domain.repositories.CierreRutaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
import com.distribuidora.huevos.domain.repositories.ProveedorRepository;
import com.distribuidora.huevos.domain.repositories.RetiroRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hoja de banco de la liquidación. Los montos salen de lo registrado en la jornada:
 *
 * <ul>
 *   <li>Bodega: efectivo neto de la caja (ya sin gastos), su ganancia y sus transferencias.
 *   <li>Ruta: efectivo y transferencias del cierre de ruta.
 *   <li>Mayoristas: abonos en efectivo y por transferencia (no pasan por la caja).
 *   <li>Proveedores: pagos marcados como hechos desde el banco.
 *   <li>Retiros y otros pagos del dueño, del efectivo o del banco.
 * </ul>
 */
@Service
@Transactional
public class BancoDiaService {

    private final BancoDiaRepository bancoRepository;
    private final GenerarReporteCajaService reporteCaja;
    private final CierreRutaRepository cierreRutaRepository;
    private final MovimientoMayoristaRepository movimientoMayoristaRepository;
    private final MovimientoProveedorRepository movimientoProveedorRepository;
    private final RetiroRepository retiroRepository;
    private final ProveedorRepository proveedorRepository;
    private final JornadaVigente jornadaVigente;

    public BancoDiaService(
            BancoDiaRepository bancoRepository,
            GenerarReporteCajaService reporteCaja,
            CierreRutaRepository cierreRutaRepository,
            MovimientoMayoristaRepository movimientoMayoristaRepository,
            MovimientoProveedorRepository movimientoProveedorRepository,
            RetiroRepository retiroRepository,
            ProveedorRepository proveedorRepository,
            JornadaVigente jornadaVigente) {
        this.bancoRepository = bancoRepository;
        this.reporteCaja = reporteCaja;
        this.cierreRutaRepository = cierreRutaRepository;
        this.movimientoMayoristaRepository = movimientoMayoristaRepository;
        this.movimientoProveedorRepository = movimientoProveedorRepository;
        this.retiroRepository = retiroRepository;
        this.proveedorRepository = proveedorRepository;
        this.jornadaVigente = jornadaVigente;
    }

    @Transactional(readOnly = true)
    public BancoDiaResponse consultar(LocalDate fecha) {
        boolean editable = jornadaVigente.admiteCambios(fecha);
        Optional<BancoDia> anterior = bancoRepository.findUltimoAntesDe(fecha);
        Optional<BancoDia> guardado = bancoRepository.findByFecha(fecha);
        boolean requiereSaldoInicial = anterior.isEmpty();
        if (guardado.isPresent()) {
            Dinero saldoAnterior =
                    anterior.map(BancoDia::saldoFinal).orElse(guardado.get().getSaldoAnterior());
            boolean desactualizado = editable && !guardado.get().mismosValores(calcular(fecha, saldoAnterior));
            return BancoDiaResponse.de(guardado.get(), true, editable, requiereSaldoInicial, desactualizado);
        }
        Dinero saldoAnterior = anterior.map(BancoDia::saldoFinal).orElse(Dinero.cero());
        return BancoDiaResponse.de(calcular(fecha, saldoAnterior), false, editable, requiereSaldoInicial, false);
    }

    public BancoDiaResponse guardar(LocalDate fecha, GuardarBancoDiaCommand command) {
        if (!jornadaVigente.admiteCambios(fecha)) {
            throw new OperacionNoPermitidaException("La jornada de esa fecha ya está cerrada: no se puede guardar");
        }
        Optional<BancoDia> anterior = bancoRepository.findUltimoAntesDe(fecha);
        Dinero saldoAnterior;
        if (anterior.isPresent()) {
            saldoAnterior = anterior.get().saldoFinal();
        } else if (command.saldoInicial() != null) {
            saldoAnterior = Dinero.de(command.saldoInicial());
        } else {
            saldoAnterior = bancoRepository
                    .findByFecha(fecha)
                    .map(BancoDia::getSaldoAnterior)
                    .orElseThrow(() -> new OperacionNoPermitidaException(
                            "Es la primera hoja de banco: escribe el saldo inicial del cuaderno"));
        }
        BancoDia calculado = abonarAProveedores(fecha, saldoAnterior);
        Long id = bancoRepository.findByFecha(fecha).map(BancoDia::getId).orElse(null);
        BancoDia banco = BancoDia.crear(id, fecha, saldoAnterior, calculado.getMontos());
        return BancoDiaResponse.de(bancoRepository.save(banco), true, true, anterior.isEmpty(), false);
    }
    /**
     * Con lo que deja el banco del día, abona sola a las deudas con proveedores. Cada vez que se guarda
     * el banco se rehacen los abonos automáticos del día (se anulan los anteriores y se vuelven a
     * calcular), así un movimiento posterior no deja el banco en rojo ni abona dos veces.
     */
    private BancoDia abonarAProveedores(LocalDate fecha, Dinero saldoAnterior) {
        for (MovimientoProveedor previo : movimientoProveedorRepository.findByFecha(fecha)) {
            if (previo.esAbonoAutomatico()) {
                Proveedor proveedor = proveedorRepository
                        .findById(previo.getProveedorId())
                        .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor no encontrado"));
                proveedor.revertir(previo);
                proveedorRepository.save(proveedor);
                movimientoProveedorRepository.deleteById(previo.getId());
            }
        }
        BancoDia calculado = calcular(fecha, saldoAnterior);
        List<MovimientoProveedor> abonos =
                MovimientoProveedor.abonosAutomaticos(fecha, calculado.saldoFinal(), proveedorRepository.findAll());
        if (abonos.isEmpty()) {
            return calculado;
        }
        for (MovimientoProveedor abono : abonos) {
            Proveedor proveedor = proveedorRepository
                    .findById(abono.getProveedorId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor no encontrado"));
            proveedor.aplicar(abono);
            proveedorRepository.save(proveedor);
            movimientoProveedorRepository.save(abono);
        }
        return calcular(fecha, saldoAnterior);
    }

    /** Montos con los datos registrados ahora mismo en esa jornada. */
    private BancoDia calcular(LocalDate fecha, Dinero saldoAnterior) {
        Map<ConceptoBanco, Dinero> montos = new EnumMap<>(ConceptoBanco.class);
        ReporteCajaResponse caja = reporteCaja.ejecutar(fecha);
        montos.put(ConceptoBanco.EFECTIVO_BODEGA, Dinero.de(caja.getEfectivoNeto()));
        montos.put(ConceptoBanco.GANANCIA_BODEGA, Dinero.de(caja.getTotalGanancia()));
        montos.put(ConceptoBanco.TRANSFERENCIAS_BODEGA, Dinero.de(caja.getTotalTransferencia()));

        Optional<CierreRuta> ruta = cierreRutaRepository.findByFecha(fecha);
        montos.put(
                ConceptoBanco.EFECTIVO_RUTA, ruta.map(CierreRuta::getEfectivo).orElse(Dinero.cero()));
        montos.put(
                ConceptoBanco.TRANSFERENCIAS_RUTA,
                ruta.map(CierreRuta::getTransferencias).orElse(Dinero.cero()));

        List<MovimientoMayorista> mayoristas = movimientoMayoristaRepository.findByFecha(fecha);
        montos.put(ConceptoBanco.EFECTIVO_MAYORISTAS, abonos(mayoristas, TipoPago.EFECTIVO));
        montos.put(ConceptoBanco.TRANSFERENCIAS_MAYORISTAS, abonos(mayoristas, TipoPago.TRANSFERENCIA));

        Predicate<MovimientoProveedor> pagoDesdeBanco =
                m -> m.getTipo() == TipoMovimientoProveedor.PAGO && m.isDesdeBanco();
        montos.put(
                ConceptoBanco.PAGOS_PROVEEDORES,
                movimientoProveedorRepository.findByFecha(fecha).stream()
                        .filter(pagoDesdeBanco)
                        .map(MovimientoProveedor::getMonto)
                        .reduce(Dinero.cero(), Dinero::sumar));

        List<Retiro> retiros = retiroRepository.findByFecha(fecha);
        montos.put(ConceptoBanco.RETIROS_EFECTIVO, retiros(retiros, OrigenRetiro.EFECTIVO));
        montos.put(ConceptoBanco.RETIROS_BANCO, retiros(retiros, OrigenRetiro.BANCO));
        return new BancoDia(null, fecha, saldoAnterior, montos, null);
    }

    private static Dinero retiros(List<Retiro> retiros, OrigenRetiro origen) {
        return retiros.stream()
                .filter(r -> r.getOrigen() == origen)
                .map(Retiro::getMonto)
                .reduce(Dinero.cero(), Dinero::sumar);
    }

    private static Dinero abonos(List<MovimientoMayorista> movimientos, TipoPago medio) {
        return movimientos.stream()
                .filter(m -> m.getTipo() == TipoMovimientoMayorista.ABONO && m.getMedioPago() == medio)
                .map(MovimientoMayorista::getMonto)
                .reduce(Dinero.cero(), Dinero::sumar);
    }
}
