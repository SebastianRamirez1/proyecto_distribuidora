package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.domain.entities.Jornada;
import com.distribuidora.huevos.domain.enums.EstadoJornada;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.JornadaRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/**
 * Reglas comunes de fecha de jornada para los registros del día (gastos, movimientos de
 * mayoristas…): se registran con la fecha de la jornada, no con la del calendario, y una jornada
 * cerrada ya no admite cambios.
 */
@Component
public class JornadaVigente {

    private final JornadaRepository jornadaRepository;

    public JornadaVigente(JornadaRepository jornadaRepository) {
        this.jornadaRepository = jornadaRepository;
    }

    /**
     * Fecha con la que se registra algo nuevo: la de la jornada indicada (si no está cerrada) o, sin
     * jornada, la de la jornada abierta. Si aún no hay jornada abierta se crea la de hoy, igual que
     * {@link ObtenerJornadaActivaService}, para que lo registrado quede en una jornada que admite
     * cambios.
     */
    public LocalDate fechaParaRegistrar(Long jornadaId) {
        if (jornadaId == null) {
            return jornadaRepository
                    .findActiva()
                    .orElseGet(() -> jornadaRepository.save(Jornada.nueva(LocalDate.now())))
                    .getFecha();
        }
        Jornada jornada = jornadaRepository
                .findById(jornadaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Jornada no encontrada con ID: " + jornadaId));
        if (jornada.getEstado() == EstadoJornada.CERRADA) {
            throw new OperacionNoPermitidaException("La jornada ya está cerrada: no admite registros nuevos");
        }
        return jornada.getFecha();
    }

    /**
     * «Hoy» para las pantallas de consulta: la fecha de la jornada abierta (después de liquidar ya es
     * la del día siguiente) o, si no hay ninguna, la del calendario. No crea jornadas.
     */
    public LocalDate hoy() {
        return jornadaRepository.findActiva().map(Jornada::getFecha).orElseGet(LocalDate::now);
    }

    /** Verdadero si la jornada de esa fecha sigue abierta o en cierre. */
    public boolean admiteCambios(LocalDate fecha) {
        return jornadaRepository
                        .findActiva()
                        .map(Jornada::getFecha)
                        .filter(fecha::equals)
                        .isPresent()
                || jornadaRepository
                        .findEnCierre()
                        .map(Jornada::getFecha)
                        .filter(fecha::equals)
                        .isPresent();
    }
}
