package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.entities.Proveedor;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
import com.distribuidora.huevos.domain.repositories.ProveedorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Anula un movimiento registrado por error, solo mientras su jornada siga abierta o en cierre. */
@Service
@Transactional
public class AnularMovimientoProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final MovimientoProveedorRepository movimientoRepository;
    private final JornadaVigente jornadaVigente;

    public AnularMovimientoProveedorService(
            ProveedorRepository proveedorRepository,
            MovimientoProveedorRepository movimientoRepository,
            JornadaVigente jornadaVigente) {
        this.proveedorRepository = proveedorRepository;
        this.movimientoRepository = movimientoRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public void ejecutar(Long movimientoId) {
        MovimientoProveedor mov = movimientoRepository
                .findById(movimientoId)
                .orElseThrow(
                        () -> new RecursoNoEncontradoException("Movimiento no encontrado con ID: " + movimientoId));
        if (!jornadaVigente.admiteCambios(mov.getFecha())) {
            throw new OperacionNoPermitidaException("No se puede anular un movimiento de una jornada cerrada");
        }
        Proveedor proveedor = proveedorRepository
                .findById(mov.getProveedorId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor no encontrado"));
        proveedor.revertir(mov);
        proveedorRepository.save(proveedor);
        movimientoRepository.deleteById(movimientoId);
    }
}
