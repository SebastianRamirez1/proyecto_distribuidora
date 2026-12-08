package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.domain.entities.*;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.repositories.*;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AnularVentaService {

    private final VentaRepository ventaRepository;
    private final InventarioRepository inventarioRepository;
    private final CajaRepository cajaRepository;
    private final CreditoRepository creditoRepository;
    private final UbicacionRepository ubicacionRepository;
    private final JornadaVigente jornadaVigente;

    public AnularVentaService(
            VentaRepository ventaRepository,
            InventarioRepository inventarioRepository,
            CajaRepository cajaRepository,
            CreditoRepository creditoRepository,
            UbicacionRepository ubicacionRepository,
            JornadaVigente jornadaVigente) {
        this.ventaRepository = ventaRepository;
        this.inventarioRepository = inventarioRepository;
        this.cajaRepository = cajaRepository;
        this.creditoRepository = creditoRepository;
        this.ubicacionRepository = ubicacionRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public void ejecutar(Long ventaId) {
        inventarioRepository.bloquear();
        // 1. Buscar la venta
        Venta venta = ventaRepository
                .findById(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Venta no encontrada con ID: " + ventaId));

        // 2. Validar que no esté ya anulada
        if (venta.isAnulada()) {
            throw new VentaOperacionException("La venta #" + ventaId + " ya fue anulada anteriormente.");
        }

        // Una jornada cerrada ya no se modifica: ni su caja, ni su hoja, ni el huevo que vendió
        if (!jornadaVigente.admiteCambios(venta.getFecha().toLocalDate())) {
            throw new OperacionNoPermitidaException("No se puede anular una venta de una jornada cerrada");
        }

        // Un fiado que el cliente ya abonó no se anula: la plata del abono quedaría sin deuda que pagar
        if (venta.getTipoPago() == TipoPago.FIADO && venta.getCliente() != null) {
            creditoRepository
                    .findByClienteId(venta.getCliente().getId())
                    .filter(credito -> venta.calcularTotal().esMayorQue(credito.saldoPendiente()))
                    .ifPresent(credito -> {
                        throw new OperacionNoPermitidaException("No se puede anular: "
                                + venta.getCliente().getNombre()
                                + " ya abonó parte de esta deuda y el abono quedaría sin venta que pagar");
                    });
        }

        // 3. Marcar como anulada y persistir
        venta.anular();
        ventaRepository.save(venta);

        // 4. Devolver el huevo al lugar del que salió (bodega principal u otra ubicación)
        if (venta.getUbicacionId() == null) {
            Inventario inventario = inventarioRepository.findUnico();
            inventario.agregar(venta.getTipoProducto(), venta.getCantidad());
            inventarioRepository.save(inventario);
        } else {
            Ubicacion ubicacion = ubicacionRepository
                    .findById(venta.getUbicacionId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Ubicación no encontrada con ID: " + venta.getUbicacionId()));
            ubicacion.entrar(venta.getTipoProducto(), venta.getCantidad());
            ubicacionRepository.save(ubicacion);
        }

        // 5. Revertir movimiento de caja del día de la venta
        LocalDate fechaVenta = venta.getFecha().toLocalDate();
        cajaRepository.findByFecha(fechaVenta).ifPresent(caja -> {
            caja.revertirPago(venta.getTipoPago(), venta.calcularTotal());
            cajaRepository.save(caja);
        });

        // 6. Si era fiado, revertir deuda del crédito (cliente puede ser null si es público general)
        if (venta.getTipoPago() == TipoPago.FIADO && venta.getCliente() != null) {
            creditoRepository.findByClienteId(venta.getCliente().getId()).ifPresent(credito -> {
                credito.revertirDeuda(venta.calcularTotal());
                creditoRepository.save(credito);
            });
        }
    }
}
