package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarLiquidacionInventarioCommand;
import com.distribuidora.huevos.application.dto.response.LiquidacionInventarioResponse;
import com.distribuidora.huevos.domain.entities.Inventario;
import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.LiquidacionInventarioRepository;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.ExcepcionPrecio;
import com.distribuidora.huevos.domain.valueobjects.LineaLiquidacion;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bloque de inventario de la hoja de liquidación: arqueo de la bodega, huevo en otras ubicaciones
 * (según la cuenta de la app) y valor a precio de liquidación.
 */
@Service
@Transactional
public class LiquidacionInventarioService {

    private final LiquidacionInventarioRepository liquidacionRepository;
    private final InventarioRepository inventarioRepository;
    private final UbicacionRepository ubicacionRepository;
    private final JornadaVigente jornadaVigente;

    public LiquidacionInventarioService(
            LiquidacionInventarioRepository liquidacionRepository,
            InventarioRepository inventarioRepository,
            UbicacionRepository ubicacionRepository,
            JornadaVigente jornadaVigente) {
        this.liquidacionRepository = liquidacionRepository;
        this.inventarioRepository = inventarioRepository;
        this.ubicacionRepository = ubicacionRepository;
        this.jornadaVigente = jornadaVigente;
    }

    /**
     * La liquidación guardada de esa fecha; si no hay, una propuesta con el stock actual, sin
     * conteo y con los precios de la última liquidación.
     *
     * <p>Con la jornada abierta, una liquidación guardada se muestra con el stock actual (de la app
     * y de las otras ubicaciones) y su conteo y precios guardados; si el stock cambió desde que se
     * guardó (un traslado, el carro…), queda {@code desactualizada}: hay que volver a contar y
     * guardar.
     */
    @Transactional(readOnly = true)
    public LiquidacionInventarioResponse consultar(LocalDate fecha) {
        boolean editable = jornadaVigente.admiteCambios(fecha);
        Optional<LiquidacionInventario> guardada = liquidacionRepository.findByFecha(fecha);
        if (guardada.isPresent()) {
            LiquidacionInventario liq = guardada.get();
            if (!editable) {
                return LiquidacionInventarioResponse.de(liq, true, false, false);
            }
            List<LineaLiquidacion> actuales = lineasActuales(
                    tipo -> liq.linea(tipo).contado(), tipo -> liq.linea(tipo).precioBase());
            LiquidacionInventario conStockActual =
                    new LiquidacionInventario(liq.getId(), fecha, actuales, liq.getExcepciones(), liq.getGuardadaEn());
            return LiquidacionInventarioResponse.de(conStockActual, true, true, !liq.mismoStock(conStockActual));
        }
        Map<TipoProducto, Dinero> precios = liquidacionRepository
                .findUltimaAntesDe(fecha)
                .map(ultima -> LiquidacionInventario.TIPOS.stream()
                        .collect(Collectors.toMap(
                                Function.identity(), t -> ultima.linea(t).precioBase())))
                .orElse(Map.of());
        List<LineaLiquidacion> lineas = lineasActuales(tipo -> null, tipo -> precios.getOrDefault(tipo, Dinero.cero()));
        return LiquidacionInventarioResponse.de(
                new LiquidacionInventario(null, fecha, lineas, List.of(), null), false, editable, false);
    }

    public LiquidacionInventarioResponse guardar(LocalDate fecha, GuardarLiquidacionInventarioCommand command) {
        if (!jornadaVigente.admiteCambios(fecha)) {
            throw new OperacionNoPermitidaException("La jornada de esa fecha ya está cerrada: no se puede liquidar");
        }
        Map<TipoProducto, GuardarLiquidacionInventarioCommand.Linea> enviadas = command.lineas().stream()
                .collect(Collectors.toMap(
                        GuardarLiquidacionInventarioCommand.Linea::tipo, Function.identity(), (a, b) -> {
                            throw new OperacionNoPermitidaException("Un tipo de huevo aparece dos veces");
                        }));
        if (!enviadas.keySet().equals(LiquidacionInventario.TIPOS)) {
            throw new OperacionNoPermitidaException("Envía una línea por cada tipo: EXTRA, AA, A y B");
        }
        List<LineaLiquidacion> lineas = lineasActuales(
                tipo -> enviadas.get(tipo).contado(),
                tipo -> Dinero.de(enviadas.get(tipo).precioBase()));
        List<ExcepcionPrecio> excepciones = command.excepciones() == null
                ? List.of()
                : command.excepciones().stream()
                        .map(e -> new ExcepcionPrecio(e.tipo(), e.cantidad(), Dinero.de(e.precio())))
                        .toList();
        Long id = liquidacionRepository
                .findByFecha(fecha)
                .map(LiquidacionInventario::getId)
                .orElse(null);
        LiquidacionInventario liq = LiquidacionInventario.crear(id, fecha, lineas, excepciones);
        return LiquidacionInventarioResponse.de(liquidacionRepository.save(liq), true, true, false);
    }

    /** Líneas con el stock actual de la bodega y de las ubicaciones. */
    private List<LineaLiquidacion> lineasActuales(
            Function<TipoProducto, Double> contado, Function<TipoProducto, Dinero> precio) {
        Inventario bodega = inventarioRepository.findUnico();
        List<Ubicacion> ubicaciones = ubicacionRepository.findAll();
        return LiquidacionInventario.TIPOS.stream()
                .map(tipo -> new LineaLiquidacion(
                        tipo,
                        bodega.obtenerStock(tipo),
                        contado.apply(tipo),
                        ubicaciones.stream().mapToInt(u -> u.stock(tipo)).sum(),
                        precio.apply(tipo)))
                .toList();
    }
}
