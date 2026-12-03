package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.domain.entities.Gasto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.GastoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Elimina un gasto registrado por error. Solo se permite mientras su jornada siga abierta o en
 * cierre: una jornada cerrada ya no se modifica.
 */
@Service
@Transactional
public class EliminarGastoService {

    private final GastoRepository gastoRepository;
    private final JornadaVigente jornadaVigente;

    public EliminarGastoService(GastoRepository gastoRepository, JornadaVigente jornadaVigente) {
        this.gastoRepository = gastoRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public void ejecutar(Long id) {
        Gasto gasto = gastoRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Gasto no encontrado con ID: " + id));
        if (!jornadaVigente.admiteCambios(gasto.getFecha())) {
            throw new OperacionNoPermitidaException("No se puede eliminar un gasto de una jornada cerrada");
        }
        gastoRepository.deleteById(id);
    }
}
