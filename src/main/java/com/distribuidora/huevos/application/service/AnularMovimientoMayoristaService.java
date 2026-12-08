package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.domain.entities.Mayorista;
import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMayorista;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Anula un movimiento registrado por error: revierte el saldo y, si era una venta, devuelve las
 * canastas al inventario. Solo mientras su jornada siga abierta o en cierre.
 */
@Service
@Transactional
public class AnularMovimientoMayoristaService {

    private final MayoristaRepository mayoristaRepository;
    private final MovimientoMayoristaRepository movimientoRepository;
    private final StockPorOrigen stock;
    private final JornadaVigente jornadaVigente;

    public AnularMovimientoMayoristaService(
            MayoristaRepository mayoristaRepository,
            MovimientoMayoristaRepository movimientoRepository,
            StockPorOrigen stock,
            JornadaVigente jornadaVigente) {
        this.mayoristaRepository = mayoristaRepository;
        this.movimientoRepository = movimientoRepository;
        this.stock = stock;
        this.jornadaVigente = jornadaVigente;
    }

    public void ejecutar(Long movimientoId) {
        MovimientoMayorista mov = movimientoRepository
                .findById(movimientoId)
                .orElseThrow(
                        () -> new RecursoNoEncontradoException("Movimiento no encontrado con ID: " + movimientoId));
        if (!jornadaVigente.admiteCambios(mov.getFecha())) {
            throw new OperacionNoPermitidaException("No se puede anular un movimiento de una jornada cerrada");
        }
        Mayorista mayorista = mayoristaRepository
                .findById(mov.getMayoristaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Mayorista no encontrado"));
        mayorista.revertir(mov);
        mayoristaRepository.save(mayorista);

        if (mov.getTipo() == TipoMovimientoMayorista.VENTA) {
            // El huevo vuelve a donde salió
            stock.devolver(mov.getUbicacionId(), mov.getTipoProducto(), new Cantidad(mov.getCantidad()));
        }
        movimientoRepository.deleteById(movimientoId);
    }
}
