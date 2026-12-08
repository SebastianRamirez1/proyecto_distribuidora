package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.RegistrarVentaCommand;
import com.distribuidora.huevos.application.dto.response.VentaResponse;
import com.distribuidora.huevos.application.mapper.VentaMapper;
import com.distribuidora.huevos.domain.entities.*;
import com.distribuidora.huevos.domain.enums.EstadoJornada;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.PrecioInvalidoException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.repositories.*;
import com.distribuidora.huevos.domain.valueobjects.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RegistrarVentaService {

    private final ClienteRepository clienteRepository;
    private final VentaRepository ventaRepository;
    private final InventarioRepository inventarioRepository;
    private final CajaRepository cajaRepository;
    private final CreditoRepository creditoRepository;
    private final PrecioPublicoRepository precioPublicoRepository;
    private final PrecioCostoRepository precioCostoRepository;
    private final JornadaRepository jornadaRepository;
    private final UbicacionRepository ubicacionRepository;
    private final VentaMapper ventaMapper;

    public RegistrarVentaService(
            ClienteRepository clienteRepository,
            VentaRepository ventaRepository,
            InventarioRepository inventarioRepository,
            CajaRepository cajaRepository,
            CreditoRepository creditoRepository,
            PrecioPublicoRepository precioPublicoRepository,
            PrecioCostoRepository precioCostoRepository,
            JornadaRepository jornadaRepository,
            UbicacionRepository ubicacionRepository,
            VentaMapper ventaMapper) {
        this.clienteRepository = clienteRepository;
        this.ventaRepository = ventaRepository;
        this.inventarioRepository = inventarioRepository;
        this.cajaRepository = cajaRepository;
        this.creditoRepository = creditoRepository;
        this.precioPublicoRepository = precioPublicoRepository;
        this.precioCostoRepository = precioCostoRepository;
        this.jornadaRepository = jornadaRepository;
        this.ubicacionRepository = ubicacionRepository;
        this.ventaMapper = ventaMapper;
    }

    public VentaResponse ejecutar(RegistrarVentaCommand command) {
        inventarioRepository.bloquear();
        PrecioPublico precioPublico = precioPublicoRepository.findCurrent();
        PrecioCosto precioCosto = precioCostoRepository.findCurrent();
        Cantidad cantidad = new Cantidad(command.getCantidad());

        // clienteId null = venta al público general (precio público, sin fiado)
        Cliente cliente = null;
        if (command.getClienteId() != null) {
            cliente = clienteRepository
                    .findById(command.getClienteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Cliente no encontrado con ID: " + command.getClienteId()));
        }

        if (cliente == null && command.getTipoPago() == TipoPago.FIADO) {
            throw new OperacionNoPermitidaException(
                    "No se puede registrar una venta a crédito (fiado) sin seleccionar un cliente.");
        }

        // Si viene precioManual se aplica directamente (rebaja puntual);
        // de lo contrario: cliente especial usa su precio, null usa precio público.
        Precio precioUnitario = (command.getPrecioManual() != null)
                ? Precio.de(command.getPrecioManual())
                : (cliente != null)
                        ? cliente.calcularPrecio(command.getTipoProducto(), cantidad, precioPublico)
                        : precioPublico.obtenerPrecio(command.getTipoProducto());

        // Guardia: precio cero indica que los precios públicos no han sido configurados.
        if (precioUnitario.getValor().compareTo(BigDecimal.ZERO) == 0) {
            throw new PrecioInvalidoException(
                    "El precio para canastas " + command.getTipoProducto().name()
                            + " es $ 0. Configura los precios en el módulo de Precios antes de registrar ventas.");
        }

        // Costo de liquidación vigente al momento de la venta (puede ser 0 si no configurado)
        Precio costoUnitario = precioCosto.obtenerCosto(command.getTipoProducto());

        // Determinar la fecha de jornada:
        // - Si viene jornadaId explícito → usar esa jornada (venta rezagada de hoja anterior)
        // - Si no → usar la jornada ABIERTA actualmente
        LocalDate fechaJornada;
        if (command.getJornadaId() != null) {
            var jornada = jornadaRepository
                    .findById(command.getJornadaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Jornada no encontrada con ID: " + command.getJornadaId()));
            if (jornada.getEstado() == EstadoJornada.CERRADA) {
                throw new OperacionNoPermitidaException("La jornada ya está cerrada: no admite registros nuevos");
            }
            fechaJornada = jornada.getFecha();
        } else {
            fechaJornada = jornadaRepository
                    .findActiva()
                    .map(com.distribuidora.huevos.domain.entities.Jornada::getFecha)
                    .orElse(LocalDate.now());
        }
        LocalDateTime fechaVenta = LocalDateTime.of(fechaJornada, LocalTime.now());

        descontarStock(command.getUbicacionId(), command.getTipoProducto(), cantidad);

        Venta venta = new Venta(
                null,
                cliente,
                command.getTipoProducto(),
                cantidad,
                precioUnitario,
                costoUnitario,
                command.getTipoPago(),
                fechaVenta,
                command.getUbicacionId());
        venta = ventaRepository.save(venta);

        registrarEnCaja(venta);

        if (command.getTipoPago() == TipoPago.FIADO) {
            registrarCredito(cliente, venta.calcularTotal());
        }

        return ventaMapper.toResponse(venta);
    }

    /** Saca el huevo de la bodega principal o, si se indica, de otra ubicación. */
    private void descontarStock(Long ubicacionId, TipoProducto tipo, Cantidad cantidad) {
        if (ubicacionId == null) {
            Inventario inventario = inventarioRepository.findUnico();
            inventario.descontar(tipo, cantidad);
            inventarioRepository.save(inventario);
            return;
        }
        if (!Ubicacion.TIPOS.contains(tipo)) {
            throw new VentaOperacionException(
                    "Desde otras ubicaciones solo se venden canastas enteras: las medias salen de la bodega principal");
        }
        Ubicacion ubicacion = ubicacionRepository
                .findById(ubicacionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Ubicación no encontrada con ID: " + ubicacionId));
        ubicacion.sacar(tipo, cantidad);
        ubicacionRepository.save(ubicacion);
    }

    private void registrarEnCaja(Venta venta) {
        LocalDate hoy = venta.getFecha().toLocalDate();
        Caja caja = cajaRepository.findByFecha(hoy).orElse(Caja.nueva(hoy));
        caja.registrarPago(venta.getTipoPago(), venta.calcularTotal());
        cajaRepository.save(caja);
    }

    private void registrarCredito(Cliente cliente, Dinero monto) {
        Credito credito =
                creditoRepository.findByClienteId(cliente.getId()).orElse(Credito.nuevo(cliente, Dinero.cero()));
        credito.agregarDeuda(monto);
        creditoRepository.save(credito);
    }
}
