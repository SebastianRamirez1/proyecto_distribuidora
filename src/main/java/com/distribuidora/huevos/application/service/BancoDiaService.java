package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarBancoDiaCommand;
import com.distribuidora.huevos.application.dto.response.BancoDiaResponse;
import com.distribuidora.huevos.application.dto.response.ReporteCajaResponse;
import com.distribuidora.huevos.domain.entities.BancoDia;
import com.distribuidora.huevos.domain.entities.CierreRuta;
import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.entities.MovimientoMenuda;
import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.entities.Retiro;
import com.distribuidora.huevos.domain.enums.ConceptoBanco;
import com.distribuidora.huevos.domain.enums.OrigenRetiro;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMayorista;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMenuda;
import com.distribuidora.huevos.domain.enums.TipoMovimientoProveedor;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.BancoDiaRepository;
import com.distribuidora.huevos.domain.repositories.CierreRutaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMenudaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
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
 *   <li>Monedas: las que se guardaron en la menuda salen del efectivo (se cuentan en C y R) y los
 *       billetes recibidos a cambio de monedas entran.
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
    private final MovimientoMenudaRepository movimientoMenudaRepository;
    private final JornadaVigente jornadaVigente;

    public BancoDiaService(
            BancoDiaRepository bancoRepository,
            GenerarReporteCajaService reporteCaja,
            CierreRutaRepository cierreRutaRepository,
            MovimientoMayoristaRepository movimientoMayoristaRepository,
            MovimientoProveedorRepository movimientoProveedorRepository,
            RetiroRepository retiroRepository,
            MovimientoMenudaRepository movimientoMenudaRepository,
            JornadaVigente jornadaVigente) {
        this.bancoRepository = bancoRepository;
        this.reporteCaja = reporteCaja;
        this.cierreRutaRepository = cierreRutaRepository;
        this.movimientoMayoristaRepository = movimientoMayoristaRepository;
        this.movimientoProveedorRepository = movimientoProveedorRepository;
        this.retiroRepository = retiroRepository;
        this.movimientoMenudaRepository = movimientoMenudaRepository;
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
            BancoDia actual = calcular(fecha, saldoAnterior);
            boolean desactualizado = editable && !guardado.get().mismosValores(actual);
            return BancoDiaResponse.de(
                    guardado.get(), true, editable, requiereSaldoInicial, desactualizado, actual.saldoFinal());
        }
        Dinero saldoAnterior = anterior.map(BancoDia::saldoFinal).orElse(Dinero.cero());
        BancoDia actual = calcular(fecha, saldoAnterior);
        return BancoDiaResponse.de(actual, false, editable, requiereSaldoInicial, false, actual.saldoFinal());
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
        BancoDia calculado = calcular(fecha, saldoAnterior);
        Long id = bancoRepository.findByFecha(fecha).map(BancoDia::getId).orElse(null);
        BancoDia banco = BancoDia.crear(id, fecha, saldoAnterior, calculado.getMontos());
        BancoDia guardado = bancoRepository.save(banco);
        return BancoDiaResponse.de(guardado, true, true, anterior.isEmpty(), false, guardado.saldoFinal());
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

        List<MovimientoMenuda> monedas = movimientoMenudaRepository.findByFecha(fecha);
        montos.put(ConceptoBanco.MONEDAS_A_MENUDA, monedas(monedas, TipoMovimientoMenuda.ENTRA));
        montos.put(ConceptoBanco.BILLETES_POR_MONEDAS, monedas(monedas, TipoMovimientoMenuda.SALE));
        return new BancoDia(null, fecha, saldoAnterior, montos, null);
    }

    private static Dinero retiros(List<Retiro> retiros, OrigenRetiro origen) {
        return retiros.stream()
                .filter(r -> r.getOrigen() == origen)
                .map(Retiro::getMonto)
                .reduce(Dinero.cero(), Dinero::sumar);
    }

    private static Dinero monedas(List<MovimientoMenuda> movimientos, TipoMovimientoMenuda tipo) {
        return movimientos.stream()
                .filter(m -> m.tipo() == tipo)
                .map(MovimientoMenuda::monto)
                .reduce(Dinero.cero(), Dinero::sumar);
    }

    private static Dinero abonos(List<MovimientoMayorista> movimientos, TipoPago medio) {
        return movimientos.stream()
                .filter(m -> m.getTipo() == TipoMovimientoMayorista.ABONO && m.getMedioPago() == medio)
                .map(MovimientoMayorista::getMonto)
                .reduce(Dinero.cero(), Dinero::sumar);
    }
}
