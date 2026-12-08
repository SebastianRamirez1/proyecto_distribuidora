package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.MovimientoUbicacionCommand;
import com.distribuidora.huevos.application.dto.response.MovimientoUbicacionResponse;
import com.distribuidora.huevos.domain.entities.Inventario;
import com.distribuidora.huevos.domain.entities.MovimientoUbicacion;
import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.enums.TipoMovimientoUbicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoUbicacionRepository;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra y anula movimientos de huevo en una ubicación.
 *
 * <ul>
 *   <li>Entrada desde la bodega: baja el inventario de la bodega y sube el de la ubicación.
 *   <li>Salida hacia la bodega: al revés.
 *   <li>Sin bodega (descarga de un carro, sobrante de ruta, domicilios): solo cambia la ubicación.
 * </ul>
 */
@Service
@Transactional
public class MovimientoUbicacionService {

    private final UbicacionRepository ubicacionRepository;
    private final MovimientoUbicacionRepository movimientoRepository;
    private final InventarioRepository inventarioRepository;
    private final JornadaVigente jornadaVigente;

    public MovimientoUbicacionService(
            UbicacionRepository ubicacionRepository,
            MovimientoUbicacionRepository movimientoRepository,
            InventarioRepository inventarioRepository,
            JornadaVigente jornadaVigente) {
        this.ubicacionRepository = ubicacionRepository;
        this.movimientoRepository = movimientoRepository;
        this.inventarioRepository = inventarioRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public MovimientoUbicacionResponse registrar(Long ubicacionId, MovimientoUbicacionCommand command) {
        inventarioRepository.bloquear();
        Ubicacion ubicacion = buscar(ubicacionId);
        LocalDate fecha = jornadaVigente.fechaParaRegistrar(command.jornadaId());
        Cantidad cantidad = new Cantidad(command.cantidad());
        MovimientoUbicacion mov = MovimientoUbicacion.nuevo(
                ubicacionId,
                fecha,
                command.tipo(),
                command.tipoProducto(),
                cantidad,
                command.conBodega(),
                command.descripcion());
        aplicar(ubicacion, mov.getTipo(), mov.getTipoProducto(), cantidad, mov.isConBodega());
        ubicacionRepository.save(ubicacion);
        return MovimientoUbicacionResponse.de(movimientoRepository.save(mov));
    }

    /** Anula un movimiento de la jornada abierta o en cierre aplicando el movimiento contrario. */
    public void anular(Long movimientoId) {
        inventarioRepository.bloquear();
        MovimientoUbicacion mov = movimientoRepository
                .findById(movimientoId)
                .orElseThrow(
                        () -> new RecursoNoEncontradoException("Movimiento no encontrado con ID: " + movimientoId));
        if (!jornadaVigente.admiteCambios(mov.getFecha())) {
            throw new OperacionNoPermitidaException("No se puede anular un movimiento de una jornada cerrada");
        }
        Ubicacion ubicacion = buscar(mov.getUbicacionId());
        TipoMovimientoUbicacion contrario = mov.getTipo() == TipoMovimientoUbicacion.ENTRADA
                ? TipoMovimientoUbicacion.SALIDA
                : TipoMovimientoUbicacion.ENTRADA;
        aplicar(ubicacion, contrario, mov.getTipoProducto(), new Cantidad(mov.getCantidad()), mov.isConBodega());
        ubicacionRepository.save(ubicacion);
        movimientoRepository.deleteById(movimientoId);
    }

    private void aplicar(
            Ubicacion ubicacion,
            TipoMovimientoUbicacion tipo,
            TipoProducto tipoProducto,
            Cantidad cantidad,
            boolean conBodega) {
        Inventario bodega = conBodega ? inventarioRepository.findUnico() : null;
        if (tipo == TipoMovimientoUbicacion.ENTRADA) {
            if (bodega != null) {
                bodega.descontar(tipoProducto, cantidad);
            }
            ubicacion.entrar(tipoProducto, cantidad);
        } else {
            ubicacion.sacar(tipoProducto, cantidad);
            if (bodega != null) {
                bodega.agregar(tipoProducto, cantidad);
            }
        }
        if (bodega != null) {
            inventarioRepository.save(bodega);
        }
    }

    private Ubicacion buscar(Long id) {
        return ubicacionRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Ubicación no encontrada con ID: " + id));
    }
}
