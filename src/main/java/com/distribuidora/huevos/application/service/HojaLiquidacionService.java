package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarHojaLiquidacionCommand;
import com.distribuidora.huevos.application.dto.response.HojaLiquidacionResponse;
import com.distribuidora.huevos.domain.entities.BancoDia;
import com.distribuidora.huevos.domain.entities.CierreRuta;
import com.distribuidora.huevos.domain.entities.Credito;
import com.distribuidora.huevos.domain.entities.HojaLiquidacion;
import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.entities.Mayorista;
import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.entities.Proveedor;
import com.distribuidora.huevos.domain.enums.ConceptoBanco;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMenuda;
import com.distribuidora.huevos.domain.enums.TipoMovimientoProveedor;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.BancoDiaRepository;
import com.distribuidora.huevos.domain.repositories.CierreRutaRepository;
import com.distribuidora.huevos.domain.repositories.CreditoRepository;
import com.distribuidora.huevos.domain.repositories.EntradaInventarioRepository;
import com.distribuidora.huevos.domain.repositories.GastoRepository;
import com.distribuidora.huevos.domain.repositories.HojaLiquidacionRepository;
import com.distribuidora.huevos.domain.repositories.LiquidacionInventarioRepository;
import com.distribuidora.huevos.domain.repositories.MayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MermaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMenudaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
import com.distribuidora.huevos.domain.repositories.ProveedorRepository;
import com.distribuidora.huevos.domain.repositories.RetiroRepository;
import com.distribuidora.huevos.domain.valueobjects.CuadreHoja;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja.Donde;
import com.distribuidora.huevos.domain.valueobjects.DiagnosticoHoja.Registro;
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
    private final EntradaInventarioRepository entradaRepository;
    private final GastoRepository gastoRepository;
    private final RetiroRepository retiroRepository;
    private final ProveedorRepository proveedorRepository;
    private final MovimientoMenudaRepository movimientoMenudaRepository;
    private final MermaRepository mermaRepository;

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
            JornadaVigente jornadaVigente,
            EntradaInventarioRepository entradaRepository,
            GastoRepository gastoRepository,
            RetiroRepository retiroRepository,
            ProveedorRepository proveedorRepository,
            MovimientoMenudaRepository movimientoMenudaRepository,
            MermaRepository mermaRepository) {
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
        this.entradaRepository = entradaRepository;
        this.gastoRepository = gastoRepository;
        this.retiroRepository = retiroRepository;
        this.proveedorRepository = proveedorRepository;
        this.movimientoMenudaRepository = movimientoMenudaRepository;
        this.mermaRepository = mermaRepository;
    }

    @Transactional(readOnly = true)
    public HojaLiquidacionResponse consultar(LocalDate fecha) {
        boolean editable = jornadaVigente.admiteCambios(fecha);
        HojaLiquidacion anterior = hojaRepository.findUltimaAntesDe(fecha).orElse(null);
        Optional<HojaLiquidacion> guardada = hojaRepository.findByFecha(fecha);
        Calculo calculo = calcular(fecha);
        List<ConceptoHoja> revisar = editable ? revisar(fecha) : List.of();
        CuadreHoja cuadre = cuadre(fecha, calculo);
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
                    menudaEstimadaSugerida(anterior, calculo.monedas()),
                    calculo.monedas(),
                    calculo.retiros(),
                    cuadre,
                    diagnostico(fecha, guardada.get(), anterior, cuadre, calculo),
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
                menudaEstimadaSugerida(anterior, calculo.monedas()),
                calculo.monedas(),
                calculo.retiros(),
                cuadre,
                diagnostico(fecha, propuesta, anterior, cuadre, calculo),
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
        // Las monedas pequeñas no se cuentan: si no se escriben, van las de la hoja anterior más las
        // que entraron (o menos las que salieron) hoy
        montos.put(
                ConceptoHoja.MENUDA_ESTIMADA,
                command.menudaEstimada() != null
                        ? Dinero.de(command.menudaEstimada())
                        : Dinero.de(Optional.ofNullable(menudaEstimadaSugerida(
                                        hojaRepository.findUltimaAntesDe(fecha).orElse(null), calculo.monedas()))
                                .orElse(BigDecimal.ZERO)));
        montos.put(ConceptoHoja.REGUERO, Dinero.de(command.reguero()));
        Long id = hojaRepository.findByFecha(fecha).map(HojaLiquidacion::getId).orElse(null);
        HojaLiquidacion hoja = hojaRepository.save(HojaLiquidacion.crear(id, fecha, montos));
        HojaLiquidacion anterior = hojaRepository.findUltimaAntesDe(fecha).orElse(null);
        CuadreHoja cuadre = cuadre(fecha, calculo);
        return HojaLiquidacionResponse.de(
                hoja,
                true,
                true,
                false,
                List.of(),
                anterior,
                calculo.regueroRuta(),
                menudaEstimadaSugerida(anterior, calculo.monedas()),
                calculo.monedas(),
                calculo.retiros(),
                cuadre,
                diagnostico(fecha, hoja, anterior, cuadre, calculo),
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
        Map<ConceptoHoja, Dinero> monedas = new EnumMap<>(ConceptoHoja.class);
        movimientoMenudaRepository.findByFecha(fecha).forEach(m -> monedas.merge(m.lugar(), m.efecto(), Dinero::sumar));
        return new Calculo(montos, List.copyOf(pendientes), regueroRuta, retiros, monedas);
    }

    /**
     * Monedas de 200, 100 y 50 que se proponen: las de la hoja anterior más las que entraron (o menos
     * las que salieron) hoy. Nulo si esa hoja no las tenía separadas (antes iban dentro de la menuda
     * contada): la primera vez se escriben.
     */
    private static BigDecimal menudaEstimadaSugerida(HojaLiquidacion anterior, Map<ConceptoHoja, Dinero> monedas) {
        if (anterior == null) {
            return null;
        }
        BigDecimal valor = anterior.monto(ConceptoHoja.MENUDA_ESTIMADA).getValor();
        if (valor.signum() <= 0) {
            return null;
        }
        Dinero deHoy = monedas.getOrDefault(ConceptoHoja.MENUDA_ESTIMADA, Dinero.cero());
        return valor.add(deHoy.getValor()).max(BigDecimal.ZERO);
    }

    /**
     * Cuánto cambió la menuda (C, R y el tarro de monedas pequeñas) frente a la hoja anterior, sin el
     * reguero que trajo la ruta ni las monedas anotadas hoy. Nulo si no se puede saber: es la primera
     * hoja o la menuda de hoy aún no se ha guardado.
     */
    private static Dinero cambioMenuda(HojaLiquidacion hoja, HojaLiquidacion anterior, Calculo calculo) {
        if (anterior == null || hoja.getGuardadaEn() == null) {
            return null;
        }
        Dinero regueroRuta =
                Dinero.de(Optional.ofNullable(calculo.regueroRuta()).orElse(BigDecimal.ZERO));
        Dinero anotado = calculo.monedas().values().stream().reduce(regueroRuta, Dinero::sumar);
        return hoja.menuda().restar(anterior.menuda()).restar(anotado);
    }

    /**
     * Lo que explica el cambio del total: retiros, gastos de la caja, ventas a mayoristas, huevo fiado
     * que llegó, huevo dañado o repuesto y abonos a proveedores desde el banco.
     */
    private CuadreHoja cuadre(LocalDate fecha, Calculo calculo) {
        return CuadreHoja.calcular(
                calculo.retiros(),
                Dinero.de(Optional.ofNullable(reporteCaja.ejecutar(fecha).getTotalGastos())
                        .orElse(BigDecimal.ZERO)),
                movimientoMayoristaRepository.findByFecha(fecha),
                movimientoProveedorRepository.findByFecha(fecha),
                mermaRepository.findByFecha(fecha),
                liquidacionRepository.findByFecha(fecha).orElse(null));
    }

    /**
     * Dónde buscar lo que no cuadra: cruza lo sin explicar con el huevo que entró, la deuda nueva, el
     * conteo, los gastos, retiros, pagos desde el banco, las monedas y la menuda de la hoja.
     */
    private DiagnosticoHoja diagnostico(
            LocalDate fecha, HojaLiquidacion hoja, HojaLiquidacion anterior, CuadreHoja cuadre, Calculo calculo) {
        Dinero sinExplicar = anterior == null ? null : cuadre.sinExplicar(hoja.diferenciaCon(anterior));
        Map<Long, String> proveedores = proveedorRepository.findAll().stream()
                .collect(Collectors.toMap(Proveedor::getId, Proveedor::getNombre));
        List<MovimientoProveedor> movimientos = movimientoProveedorRepository.findByFecha(fecha);
        List<Registro> registros = new ArrayList<>();
        gastoRepository
                .findByFecha(fecha)
                .forEach(g -> registros.add(
                        new Registro("el gasto «" + g.getConcepto() + "»", g.getMonto(), 1, Donde.GASTOS)));
        retiroRepository
                .findByFecha(fecha)
                .forEach(r -> registros.add(
                        new Registro("el retiro «" + r.getConcepto() + "»", r.getMonto(), 1, Donde.RETIROS)));
        Dinero cargos = Dinero.cero();
        for (MovimientoProveedor m : movimientos) {
            String proveedor = proveedores.getOrDefault(m.getProveedorId(), "un proveedor");
            if (m.getTipo() == TipoMovimientoProveedor.PAGO && m.isDesdeBanco()) {
                registros.add(
                        new Registro("el pago desde el banco a " + proveedor, m.getMonto(), 1, Donde.PROVEEDORES));
            } else if (m.getTipo() == TipoMovimientoProveedor.CARGO) {
                registros.add(new Registro("la deuda nueva con " + proveedor, m.getMonto(), -1, Donde.PROVEEDORES));
                cargos = cargos.sumar(m.getMonto());
            }
        }
        movimientoMenudaRepository
                .findByFecha(fecha)
                .forEach(m -> registros.add(
                        m.tipo() == TipoMovimientoMenuda.ENTRA
                                ? new Registro("el pago en monedas", m.monto(), -1, Donde.MONEDAS)
                                : new Registro("el cambio de monedas por billetes", m.monto(), 1, Donde.MONEDAS)));
        registros.add(new Registro("la menuda contada (C)", hoja.monto(ConceptoHoja.MENUDA_CONTADA), 1, Donde.MENUDA));
        registros.add(new Registro("los regueros (R)", hoja.monto(ConceptoHoja.REGUERO), 1, Donde.MENUDA));
        registros.add(new Registro(
                "el tarro de monedas pequeñas", hoja.monto(ConceptoHoja.MENUDA_ESTIMADA), 1, Donde.MENUDA));
        return DiagnosticoHoja.diagnosticar(new DiagnosticoHoja.Datos(
                sinExplicar,
                liquidacionRepository.findByFecha(fecha).orElse(null),
                entradaRepository.findByFecha(fecha),
                cargos,
                registros,
                bancoRepository.findByFecha(fecha).map(BancoDia::saldoFinal).orElse(null),
                cambioMenuda(hoja, anterior, calculo)));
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

    /** {@code monedas}: las que entraron (positivo) o salieron (negativo) hoy de cada renglón de la menuda. */
    private record Calculo(
            Map<ConceptoHoja, Dinero> montos,
            List<ConceptoHoja> pendientes,
            BigDecimal regueroRuta,
            Dinero retiros,
            Map<ConceptoHoja, Dinero> monedas) {}
}
