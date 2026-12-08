package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarHojaLiquidacionCommand;
import com.distribuidora.huevos.application.dto.response.HojaLiquidacionResponse;
import com.distribuidora.huevos.domain.entities.BancoDia;
import com.distribuidora.huevos.domain.entities.CierreRuta;
import com.distribuidora.huevos.domain.entities.Credito;
import com.distribuidora.huevos.domain.entities.HojaLiquidacion;
import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.entities.Mayorista;
import com.distribuidora.huevos.domain.enums.ConceptoBanco;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.BancoDiaRepository;
import com.distribuidora.huevos.domain.repositories.CierreRutaRepository;
import com.distribuidora.huevos.domain.repositories.CreditoRepository;
import com.distribuidora.huevos.domain.repositories.HojaLiquidacionRepository;
import com.distribuidora.huevos.domain.repositories.LiquidacionInventarioRepository;
import com.distribuidora.huevos.domain.repositories.MayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
import com.distribuidora.huevos.domain.valueobjects.CuadreHoja;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hoja de liquidación del día. Junta lo que ya está guardado en la jornada:
 *
 * <ul>
 *   <li>Fiados de la bodega: lo que deben hoy los deudores de la app.
 *   <li>Fiados de la ruta, inventario y banco: de su bloque guardado ese día.
 *   <li>Mayoristas: lo que deben hoy entre todos.
 *   <li>Menuda (C y R): la escribe el usuario.
 * </ul>
 */
@Service
@Transactional
public class HojaLiquidacionService {

    private final HojaLiquidacionRepository hojaRepository;
    private final CreditoRepository creditoRepository;
    private final CierreRutaRepository cierreRutaRepository;
    private final LiquidacionInventarioRepository liquidacionRepository;
    private final MayoristaRepository mayoristaRepository;
    private final BancoDiaRepository bancoRepository;
    private final MovimientoMayoristaRepository movimientoMayoristaRepository;
    private final MovimientoProveedorRepository movimientoProveedorRepository;
    private final GenerarReporteCajaService reporteCaja;
    private final LiquidacionInventarioService liquidacionInventario;
    private final BancoDiaService bancoDia;
    private final JornadaVigente jornadaVigente;

    public HojaLiquidacionService(
            HojaLiquidacionRepository hojaRepository,
            CreditoRepository creditoRepository,
            CierreRutaRepository cierreRutaRepository,
            LiquidacionInventarioRepository liquidacionRepository,
            MayoristaRepository mayoristaRepository,
            BancoDiaRepository bancoRepository,
            MovimientoMayoristaRepository movimientoMayoristaRepository,
            MovimientoProveedorRepository movimientoProveedorRepository,
            GenerarReporteCajaService reporteCaja,
            LiquidacionInventarioService liquidacionInventario,
            BancoDiaService bancoDia,
            JornadaVigente jornadaVigente) {
        this.hojaRepository = hojaRepository;
        this.creditoRepository = creditoRepository;
        this.cierreRutaRepository = cierreRutaRepository;
        this.liquidacionRepository = liquidacionRepository;
        this.mayoristaRepository = mayoristaRepository;
        this.bancoRepository = bancoRepository;
        this.movimientoMayoristaRepository = movimientoMayoristaRepository;
        this.movimientoProveedorRepository = movimientoProveedorRepository;
        this.reporteCaja = reporteCaja;
        this.liquidacionInventario = liquidacionInventario;
        this.bancoDia = bancoDia;
        this.jornadaVigente = jornadaVigente;
    }

    @Transactional(readOnly = true)
    public HojaLiquidacionResponse consultar(LocalDate fecha) {
        boolean editable = jornadaVigente.admiteCambios(fecha);
        HojaLiquidacion anterior = hojaRepository.findUltimaAntesDe(fecha).orElse(null);
        Optional<HojaLiquidacion> guardada = hojaRepository.findByFecha(fecha);
        Calculo calculo = calcular(fecha);
        List<ConceptoHoja> revisar = editable ? revisar(fecha) : List.of();
        if (guardada.isPresent()) {
            boolean desactualizada = editable
                    && !guardada.get().mismosAutomaticos(new HojaLiquidacion(null, fecha, calculo.montos(), null));
            return HojaLiquidacionResponse.de(
                    guardada.get(),
                    true,
                    editable,
                    desactualizada,
                    calculo.pendientes(),
                    anterior,
                    calculo.regueroRuta(),
                    menudaEstimadaSugerida(anterior),
                    calculo.retiros(),
                    cuadre(fecha, calculo),
                    revisar);
        }
        HojaLiquidacion propuesta = new HojaLiquidacion(null, fecha, calculo.montos(), null);
        return HojaLiquidacionResponse.de(
                propuesta,
                false,
                editable,
                false,
                calculo.pendientes(),
                anterior,
                calculo.regueroRuta(),
                menudaEstimadaSugerida(anterior),
                calculo.retiros(),
                cuadre(fecha, calculo),
                revisar);
    }

    /** Días con hoja guardada, del más reciente al más antiguo: para ver liquidaciones anteriores. */
    @Transactional(readOnly = true)
    public List<LocalDate> fechasGuardadas() {
        return hojaRepository.findFechas();
    }

    public HojaLiquidacionResponse guardar(LocalDate fecha, GuardarHojaLiquidacionCommand command) {
        if (!jornadaVigente.admiteCambios(fecha)) {
            throw new OperacionNoPermitidaException("La jornada de esa fecha ya está cerrada: no se puede guardar");
        }
        Calculo calculo = calcular(fecha);
        if (!calculo.pendientes().isEmpty()) {
            throw new OperacionNoPermitidaException("Antes de la hoja guarda: "
                    + calculo.pendientes().stream()
                            .map(HojaLiquidacionService::nombre)
                            .collect(Collectors.joining(", ")));
        }
        Map<ConceptoHoja, Dinero> montos = new EnumMap<>(calculo.montos());
        montos.put(ConceptoHoja.MENUDA_CONTADA, Dinero.de(command.menudaContada()));
        // Las monedas pequeñas no se cuentan: si no se escriben, se arrastran de la hoja anterior
        montos.put(
                ConceptoHoja.MENUDA_ESTIMADA,
                command.menudaEstimada() != null
                        ? Dinero.de(command.menudaEstimada())
                        : Dinero.de(Optional.ofNullable(menudaEstimadaSugerida(
                                        hojaRepository.findUltimaAntesDe(fecha).orElse(null)))
                                .orElse(BigDecimal.ZERO)));
        montos.put(ConceptoHoja.REGUERO, Dinero.de(command.reguero()));
        Long id = hojaRepository.findByFecha(fecha).map(HojaLiquidacion::getId).orElse(null);
        HojaLiquidacion hoja = hojaRepository.save(HojaLiquidacion.crear(id, fecha, montos));
        HojaLiquidacion anterior = hojaRepository.findUltimaAntesDe(fecha).orElse(null);
        return HojaLiquidacionResponse.de(
                hoja,
                true,
                true,
                false,
                List.of(),
                anterior,
                calculo.regueroRuta(),
                menudaEstimadaSugerida(anterior),
                calculo.retiros(),
                cuadre(fecha, calculo),
                revisar(fecha));
    }

    /** Renglones automáticos con lo registrado ahora y los bloques del día que faltan. */
    private Calculo calcular(LocalDate fecha) {
        Map<ConceptoHoja, Dinero> montos = new EnumMap<>(ConceptoHoja.class);
        List<ConceptoHoja> pendientes = new ArrayList<>();

        montos.put(
                ConceptoHoja.FIADOS_BODEGA,
                creditoRepository.findDeudores().stream()
                        .map(Credito::saldoPendiente)
                        .reduce(Dinero.cero(), Dinero::sumar));

        Optional<CierreRuta> ruta = cierreRutaRepository.findByFecha(fecha);
        montos.put(ConceptoHoja.FIADOS_RUTA, ruta.map(CierreRuta::totalFiados).orElse(Dinero.cero()));
        if (ruta.isEmpty()) {
            pendientes.add(ConceptoHoja.FIADOS_RUTA);
        }

        Optional<LiquidacionInventario> inventario = liquidacionRepository.findByFecha(fecha);
        montos.put(
                ConceptoHoja.INVENTARIO,
                inventario.map(LiquidacionInventario::total).orElse(Dinero.cero()));
        if (inventario.isEmpty()) {
            pendientes.add(ConceptoHoja.INVENTARIO);
        }

        montos.put(
                ConceptoHoja.MAYORISTAS,
                mayoristaRepository.findAll().stream().map(Mayorista::getSaldo).reduce(Dinero.cero(), Dinero::sumar));

        Optional<BancoDia> banco = bancoRepository.findByFecha(fecha);
        montos.put(ConceptoHoja.BANCO, banco.map(BancoDia::saldoFinal).orElse(Dinero.cero()));
        if (banco.isEmpty()) {
            pendientes.add(ConceptoHoja.BANCO);
        }

        BigDecimal regueroRuta = ruta.map(r -> r.getReguero().getValor()).orElse(null);
        Dinero retiros = banco.map(
                        b -> b.monto(ConceptoBanco.RETIROS_EFECTIVO).sumar(b.monto(ConceptoBanco.RETIROS_BANCO)))
                .orElse(Dinero.cero());
        return new Calculo(montos, List.copyOf(pendientes), regueroRuta, retiros);
    }

    /**
     * Monedas de 200, 100 y 50 que se proponen: las de la hoja anterior. Nulo si esa hoja no las
     * tenía separadas (antes iban dentro de la menuda contada): la primera vez se escriben.
     */
    private static BigDecimal menudaEstimadaSugerida(HojaLiquidacion anterior) {
        if (anterior == null) {
            return null;
        }
        BigDecimal valor = anterior.monto(ConceptoHoja.MENUDA_ESTIMADA).getValor();
        return valor.signum() > 0 ? valor : null;
    }

    /**
     * Lo que explica el cambio del total: retiros, gastos de la caja, ventas a mayoristas, huevo fiado
     * que llegó y abonos a proveedores desde el banco.
     */
    private CuadreHoja cuadre(LocalDate fecha, Calculo calculo) {
        return CuadreHoja.calcular(
                calculo.retiros(),
                Dinero.de(Optional.ofNullable(reporteCaja.ejecutar(fecha).getTotalGastos())
                        .orElse(BigDecimal.ZERO)),
                movimientoMayoristaRepository.findByFecha(fecha),
                movimientoProveedorRepository.findByFecha(fecha),
                liquidacionRepository.findByFecha(fecha).orElse(null));
    }

    /** Bloques guardados que quedaron viejos: se movió huevo o dinero después de guardarlos. */
    private List<ConceptoHoja> revisar(LocalDate fecha) {
        List<ConceptoHoja> revisar = new ArrayList<>();
        if (liquidacionInventario.consultar(fecha).desactualizada()) {
            revisar.add(ConceptoHoja.INVENTARIO);
        }
        if (bancoDia.consultar(fecha).desactualizado()) {
            revisar.add(ConceptoHoja.BANCO);
        }
        return List.copyOf(revisar);
    }

    private static String nombre(ConceptoHoja concepto) {
        return switch (concepto) {
            case FIADOS_RUTA -> "el cierre de la ruta";
            case INVENTARIO -> "la liquidación del inventario";
            case BANCO -> "el banco del día";
            default -> concepto.name();
        };
    }

    private record Calculo(
            Map<ConceptoHoja, Dinero> montos, List<ConceptoHoja> pendientes, BigDecimal regueroRuta, Dinero retiros) {}
}
