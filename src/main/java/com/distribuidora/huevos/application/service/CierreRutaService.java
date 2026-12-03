package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarCierreRutaCommand;
import com.distribuidora.huevos.application.dto.response.CierreRutaResponse;
import com.distribuidora.huevos.domain.entities.BarrioRuta;
import com.distribuidora.huevos.domain.entities.CierreRuta;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.BarrioRutaRepository;
import com.distribuidora.huevos.domain.repositories.CierreRutaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.FiadoBarrio;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Bloque de la ruta de la hoja de liquidación: lo que la ruta entrega cada noche. */
@Service
@Transactional
public class CierreRutaService {

    private final CierreRutaRepository cierreRepository;
    private final BarrioRutaRepository barrioRepository;
    private final JornadaVigente jornadaVigente;

    public CierreRutaService(
            CierreRutaRepository cierreRepository,
            BarrioRutaRepository barrioRepository,
            JornadaVigente jornadaVigente) {
        this.cierreRepository = cierreRepository;
        this.barrioRepository = barrioRepository;
        this.jornadaVigente = jornadaVigente;
    }

    /**
     * El cierre guardado de esa fecha; si no hay, una propuesta con los barrios activos y el total
     * de fiados del último cierre (los cuadernos acumulan de un día a otro). Los montos de dinero
     * empiezan en cero.
     */
    @Transactional(readOnly = true)
    public CierreRutaResponse consultar(LocalDate fecha) {
        boolean editable = jornadaVigente.admiteCambios(fecha);
        Optional<CierreRuta> guardado = cierreRepository.findByFecha(fecha);
        if (guardado.isPresent()) {
            return CierreRutaResponse.de(guardado.get(), true, editable);
        }
        Map<Long, Dinero> anteriores = cierreRepository
                .findUltimoAntesDe(fecha)
                .map(c -> c.getFiados().stream().collect(Collectors.toMap(FiadoBarrio::barrioId, FiadoBarrio::total)))
                .orElse(Map.of());
        List<FiadoBarrio> fiados = barrioRepository.findAll().stream()
                .filter(BarrioRuta::isActivo)
                .map(b -> new FiadoBarrio(b.getId(), b.getNombre(), anteriores.getOrDefault(b.getId(), Dinero.cero())))
                .toList();
        CierreRuta propuesta = new CierreRuta(null, fecha, fiados, Dinero.cero(), Dinero.cero(), Dinero.cero(), null);
        return CierreRutaResponse.de(propuesta, false, editable);
    }

    public CierreRutaResponse guardar(LocalDate fecha, GuardarCierreRutaCommand command) {
        if (!jornadaVigente.admiteCambios(fecha)) {
            throw new OperacionNoPermitidaException("La jornada de esa fecha ya está cerrada: no se puede guardar");
        }
        List<FiadoBarrio> fiados = command.fiados().stream()
                .map(f -> {
                    BarrioRuta barrio = barrioRepository
                            .findById(f.barrioId())
                            .orElseThrow(() ->
                                    new RecursoNoEncontradoException("Barrio no encontrado con ID: " + f.barrioId()));
                    return new FiadoBarrio(barrio.getId(), barrio.getNombre(), Dinero.de(f.total()));
                })
                .toList();
        Long id = cierreRepository.findByFecha(fecha).map(CierreRuta::getId).orElse(null);
        CierreRuta cierre = CierreRuta.crear(
                id,
                fecha,
                fiados,
                Dinero.de(command.efectivo()),
                Dinero.de(command.transferencias()),
                Dinero.de(command.reguero()));
        return CierreRutaResponse.de(cierreRepository.save(cierre), true, true);
    }
}
