package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.response.MovimientoUbicacionResponse;
import com.distribuidora.huevos.application.dto.response.UbicacionResponse;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MovimientoUbicacionRepository;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultarUbicacionesService {

    private final UbicacionRepository ubicacionRepository;
    private final MovimientoUbicacionRepository movimientoRepository;

    public ConsultarUbicacionesService(
            UbicacionRepository ubicacionRepository, MovimientoUbicacionRepository movimientoRepository) {
        this.ubicacionRepository = ubicacionRepository;
        this.movimientoRepository = movimientoRepository;
    }

    public List<UbicacionResponse> listar() {
        return ubicacionRepository.findAll().stream().map(UbicacionResponse::de).toList();
    }

    public List<MovimientoUbicacionResponse> movimientos(Long ubicacionId) {
        if (ubicacionRepository.findById(ubicacionId).isEmpty()) {
            throw new RecursoNoEncontradoException("Ubicación no encontrada con ID: " + ubicacionId);
        }
        return movimientoRepository.findByUbicacionId(ubicacionId).stream()
                .map(MovimientoUbicacionResponse::de)
                .toList();
    }
}
