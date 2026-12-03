package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarUbicacionCommand;
import com.distribuidora.huevos.application.dto.response.UbicacionResponse;
import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GuardarUbicacionService {

    private final UbicacionRepository ubicacionRepository;

    public GuardarUbicacionService(UbicacionRepository ubicacionRepository) {
        this.ubicacionRepository = ubicacionRepository;
    }

    public UbicacionResponse crear(GuardarUbicacionCommand command) {
        exigirNombreLibre(command.nombre());
        return UbicacionResponse.de(ubicacionRepository.save(Ubicacion.nueva(command.nombre())));
    }

    public UbicacionResponse renombrar(Long id, GuardarUbicacionCommand command) {
        Ubicacion ubicacion = buscar(id);
        if (!ubicacion.getNombre().equalsIgnoreCase(command.nombre().trim())) {
            exigirNombreLibre(command.nombre());
        }
        ubicacion.renombrar(command.nombre());
        return UbicacionResponse.de(ubicacionRepository.save(ubicacion));
    }

    public UbicacionResponse cambiarEstado(Long id, boolean activa) {
        Ubicacion ubicacion = buscar(id);
        if (activa) {
            ubicacion.activar();
        } else {
            ubicacion.desactivar();
        }
        return UbicacionResponse.de(ubicacionRepository.save(ubicacion));
    }

    private Ubicacion buscar(Long id) {
        return ubicacionRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Ubicación no encontrada con ID: " + id));
    }

    private void exigirNombreLibre(String nombre) {
        if (ubicacionRepository.existsByNombre(nombre.trim())) {
            throw new OperacionNoPermitidaException("Ya existe una ubicación llamada " + nombre.trim());
        }
    }
}
