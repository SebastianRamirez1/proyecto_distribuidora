package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.response.MovimientoProveedorResponse;
import com.distribuidora.huevos.application.dto.response.ProveedorResponse;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
import com.distribuidora.huevos.domain.repositories.ProveedorRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultarProveedoresService {

    private final ProveedorRepository proveedorRepository;
    private final MovimientoProveedorRepository movimientoRepository;

    public ConsultarProveedoresService(
            ProveedorRepository proveedorRepository, MovimientoProveedorRepository movimientoRepository) {
        this.proveedorRepository = proveedorRepository;
        this.movimientoRepository = movimientoRepository;
    }

    public List<ProveedorResponse> listar() {
        return proveedorRepository.findAll().stream().map(ProveedorResponse::de).toList();
    }

    public List<MovimientoProveedorResponse> movimientos(Long proveedorId) {
        if (proveedorRepository.findById(proveedorId).isEmpty()) {
            throw new RecursoNoEncontradoException("Proveedor no encontrado con ID: " + proveedorId);
        }
        return movimientoRepository.findByProveedorId(proveedorId).stream()
                .map(MovimientoProveedorResponse::de)
                .toList();
    }

    /** Movimientos de todos los proveedores en una jornada (para el banco del día). */
    public List<MovimientoProveedorResponse> movimientosDelDia(LocalDate fecha) {
        return movimientoRepository.findByFecha(fecha).stream()
                .map(MovimientoProveedorResponse::de)
                .toList();
    }
}
