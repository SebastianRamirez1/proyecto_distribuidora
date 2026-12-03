package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.RegistrarGastoCommand;
import com.distribuidora.huevos.application.dto.response.GastoResponse;
import com.distribuidora.huevos.domain.entities.Gasto;
import com.distribuidora.huevos.domain.entities.Jornada;
import com.distribuidora.huevos.domain.enums.EstadoJornada;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.GastoRepository;
import com.distribuidora.huevos.domain.repositories.JornadaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra un gasto pagado con el efectivo de la bodega en la jornada activa (o en la indicada). */
@Service
@Transactional
public class RegistrarGastoService {

    private final GastoRepository gastoRepository;
    private final JornadaRepository jornadaRepository;

    public RegistrarGastoService(GastoRepository gastoRepository, JornadaRepository jornadaRepository) {
        this.gastoRepository = gastoRepository;
        this.jornadaRepository = jornadaRepository;
    }

    public GastoResponse ejecutar(RegistrarGastoCommand command) {
        LocalDate fecha = resolverFecha(command.getJornadaId());
        Gasto gasto = Gasto.nuevo(fecha, command.getConcepto(), Dinero.de(command.getMonto()));
        return GastoResponse.de(gastoRepository.save(gasto));
    }

    private LocalDate resolverFecha(Long jornadaId) {
        if (jornadaId == null) {
            return jornadaRepository.findActiva().map(Jornada::getFecha).orElse(LocalDate.now());
        }
        Jornada jornada = jornadaRepository
                .findById(jornadaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Jornada no encontrada con ID: " + jornadaId));
        if (jornada.getEstado() == EstadoJornada.CERRADA) {
            throw new OperacionNoPermitidaException("La jornada ya está cerrada: no admite gastos nuevos");
        }
        return jornada.getFecha();
    }
}
