package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.response.MayoristaResponse;
import com.distribuidora.huevos.application.dto.response.MovimientoMayoristaResponse;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultarMayoristasService {

    private final MayoristaRepository mayoristaRepository;
    private final MovimientoMayoristaRepository movimientoRepository;

    public ConsultarMayoristasService(
            MayoristaRepository mayoristaRepository, MovimientoMayoristaRepository movimientoRepository) {
        this.mayoristaRepository = mayoristaRepository;
        this.movimientoRepository = movimientoRepository;
    }

    public List<MayoristaResponse> listar() {
        return mayoristaRepository.findAll().stream().map(MayoristaResponse::de).toList();
    }

    public List<MovimientoMayoristaResponse> movimientos(Long mayoristaId) {
        if (mayoristaRepository.findById(mayoristaId).isEmpty()) {
            throw new RecursoNoEncontradoException("Mayorista no encontrado con ID: " + mayoristaId);
        }
        return movimientoRepository.findByMayoristaId(mayoristaId).stream()
                .map(MovimientoMayoristaResponse::de)
                .toList();
    }

    /** Movimientos de todos los mayoristas en una jornada (para la hoja y el banco del día). */
    public List<MovimientoMayoristaResponse> movimientosDelDia(LocalDate fecha) {
        return movimientoRepository.findByFecha(fecha).stream()
                .map(MovimientoMayoristaResponse::de)
                .toList();
    }
}
