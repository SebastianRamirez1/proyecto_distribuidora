package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.AbonoRepository;
import com.distribuidora.huevos.domain.repositories.CargaSaldoRepository;
import com.distribuidora.huevos.domain.repositories.ClienteRepository;
import com.distribuidora.huevos.domain.repositories.CreditoRepository;
import com.distribuidora.huevos.domain.repositories.FacturaRepository;
import com.distribuidora.huevos.domain.repositories.VentaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Borra un cliente creado por error. Un cliente con ventas, abonos, saldo anterior o facturas no se
 * borra: esas son la historia de la plata (y de los días ya cerrados) y no pueden desaparecer.
 */
@Service
@Transactional
public class EliminarClienteService {

    private final ClienteRepository clienteRepository;
    private final FacturaRepository facturaRepository;
    private final VentaRepository ventaRepository;
    private final AbonoRepository abonoRepository;
    private final CargaSaldoRepository cargaSaldoRepository;
    private final CreditoRepository creditoRepository;

    public EliminarClienteService(
            ClienteRepository clienteRepository,
            FacturaRepository facturaRepository,
            VentaRepository ventaRepository,
            AbonoRepository abonoRepository,
            CargaSaldoRepository cargaSaldoRepository,
            CreditoRepository creditoRepository) {
        this.clienteRepository = clienteRepository;
        this.facturaRepository = facturaRepository;
        this.ventaRepository = ventaRepository;
        this.abonoRepository = abonoRepository;
        this.cargaSaldoRepository = cargaSaldoRepository;
        this.creditoRepository = creditoRepository;
    }

    public void ejecutar(Long id) {
        var cliente = clienteRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente no encontrado con ID: " + id));

        if (ventaRepository.existsByClienteId(id)
                || !abonoRepository.findByClienteIdOrderByFechaDesc(id).isEmpty()
                || !cargaSaldoRepository.findByClienteIdOrderByFechaAsc(id).isEmpty()
                || !facturaRepository.findByClienteIdOrderByFechaDesc(id).isEmpty()) {
            throw new OperacionNoPermitidaException("No se puede eliminar a " + cliente.getNombre()
                    + ": tiene ventas, abonos o facturas registradas y son parte de la historia de la caja");
        }

        // Sin historia: solo queda su crédito en cero, si alguna vez se creó
        creditoRepository.deleteByClienteId(id);
        clienteRepository.deleteById(id);
    }
}
