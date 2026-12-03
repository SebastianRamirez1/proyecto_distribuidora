package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarBarrioRutaCommand;
import com.distribuidora.huevos.application.dto.response.BarrioRutaResponse;
import com.distribuidora.huevos.domain.entities.BarrioRuta;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.BarrioRutaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Barrios de la ruta (cada uno con su cuaderno de fiados). */
@Service
@Transactional
public class BarrioRutaService {

    private final BarrioRutaRepository barrioRepository;

    public BarrioRutaService(BarrioRutaRepository barrioRepository) {
        this.barrioRepository = barrioRepository;
    }

    @Transactional(readOnly = true)
    public List<BarrioRutaResponse> listar() {
        return barrioRepository.findAll().stream().map(BarrioRutaResponse::de).toList();
    }

    public BarrioRutaResponse crear(GuardarBarrioRutaCommand command) {
        exigirNombreLibre(command.nombre());
        return BarrioRutaResponse.de(barrioRepository.save(BarrioRuta.nuevo(command.nombre())));
    }

    public BarrioRutaResponse renombrar(Long id, GuardarBarrioRutaCommand command) {
        BarrioRuta barrio = buscar(id);
        if (!barrio.getNombre().equalsIgnoreCase(command.nombre().trim())) {
            exigirNombreLibre(command.nombre());
        }
        barrio.renombrar(command.nombre());
        return BarrioRutaResponse.de(barrioRepository.save(barrio));
    }

    public BarrioRutaResponse cambiarEstado(Long id, boolean activo) {
        BarrioRuta barrio = buscar(id);
        if (activo) {
            barrio.activar();
        } else {
            barrio.desactivar();
        }
        return BarrioRutaResponse.de(barrioRepository.save(barrio));
    }

    private BarrioRuta buscar(Long id) {
        return barrioRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Barrio no encontrado con ID: " + id));
    }

    private void exigirNombreLibre(String nombre) {
        if (barrioRepository.existsByNombre(nombre.trim())) {
            throw new OperacionNoPermitidaException("Ya existe un barrio llamado " + nombre.trim());
        }
    }
}
