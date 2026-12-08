package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.MovimientoCarroCommand;
import com.distribuidora.huevos.application.dto.response.CarroRutaResponse;
import com.distribuidora.huevos.domain.entities.CarroDelDia;
import com.distribuidora.huevos.domain.entities.Inventario;
import com.distribuidora.huevos.domain.entities.MovimientoCarro;
import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoCarroRepository;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carro de la ruta: el huevo que se carga sale de la bodega principal o de una ubicación; el que
 * sobra vuelve a la bodega o a una ubicación, o se queda en el carro para mañana. Lo que no vuelve se
 * vendió en la ruta. Las cargas «para mañana» se hacen la noche anterior y empiezan el carro del día
 * siguiente.
 */
@Service
@Transactional
public class CarroRutaService {

    private final MovimientoCarroRepository movimientoRepository;
    private final InventarioRepository inventarioRepository;
    private final UbicacionRepository ubicacionRepository;
    private final JornadaVigente jornadaVigente;

    public CarroRutaService(
            MovimientoCarroRepository movimientoRepository,
            InventarioRepository inventarioRepository,
            UbicacionRepository ubicacionRepository,
            JornadaVigente jornadaVigente) {
        this.movimientoRepository = movimientoRepository;
        this.inventarioRepository = inventarioRepository;
        this.ubicacionRepository = ubicacionRepository;
        this.jornadaVigente = jornadaVigente;
    }

    @Transactional(readOnly = true)
    public CarroRutaResponse consultar(LocalDate fecha) {
        return CarroRutaResponse.de(fecha, jornadaVigente.admiteCambios(fecha), carroDe(fecha));
    }

    public CarroRutaResponse registrar(LocalDate fecha, MovimientoCarroCommand command) {
        inventarioRepository.bloquear();
        exigirEditable(fecha);
        MovimientoCarro mov = MovimientoCarro.nuevo(
                fecha,
                command.tipo(),
                command.ubicacionId(),
                command.tipoProducto(),
                new Cantidad(command.cantidad()),
                command.paraSiguiente());
        if (!mov.esCarga()) {
            carroDe(fecha).validarDevolucion(mov.getTipoProducto(), mov.getCantidad());
        }
        if (mov.tocaBodega()) {
            mover(mov, mov.esCarga());
        }
        movimientoRepository.save(mov);
        return consultar(fecha);
    }

    /** Anula una carga o devolución de una jornada abierta o en cierre, deshaciendo su efecto. */
    public CarroRutaResponse anular(Long movimientoId) {
        inventarioRepository.bloquear();
        MovimientoCarro mov = movimientoRepository
                .findById(movimientoId)
                .orElseThrow(() ->
                        new RecursoNoEncontradoException("Movimiento del carro no encontrado con ID: " + movimientoId));
        exigirEditable(mov.getFecha());
        if (mov.isParaSiguiente() && movimientoRepository.existeDespuesDe(mov.getFecha())) {
            throw new OperacionNoPermitidaException(
                    "Ese huevo ya salió en la ruta del día siguiente: no se puede anular");
        }
        carroDe(mov.getFecha()).validarAnulacion(mov);
        if (mov.tocaBodega()) {
            mover(mov, !mov.esCarga());
        }
        movimientoRepository.deleteById(movimientoId);
        return consultar(mov.getFecha());
    }

    /** {@code sacar}: el huevo sale del origen hacia el carro; si no, vuelve del carro al destino. */
    private void mover(MovimientoCarro mov, boolean sacar) {
        Cantidad cantidad = new Cantidad(mov.getCantidad());
        if (mov.getUbicacionId() == null) {
            Inventario bodega = inventarioRepository.findUnico();
            if (sacar) {
                bodega.descontar(mov.getTipoProducto(), cantidad);
            } else {
                bodega.agregar(mov.getTipoProducto(), cantidad);
            }
            inventarioRepository.save(bodega);
            return;
        }
        Ubicacion ubicacion = ubicacionRepository
                .findById(mov.getUbicacionId())
                .orElseThrow(() ->
                        new RecursoNoEncontradoException("Ubicación no encontrada con ID: " + mov.getUbicacionId()));
        if (sacar) {
            ubicacion.sacar(mov.getTipoProducto(), cantidad);
        } else {
            ubicacion.entrar(mov.getTipoProducto(), cantidad);
        }
        ubicacionRepository.save(ubicacion);
    }

    private CarroDelDia carroDe(LocalDate fecha) {
        return new CarroDelDia(
                movimientoRepository.findParaSiguienteAntesDe(fecha), movimientoRepository.findByFecha(fecha));
    }

    private void exigirEditable(LocalDate fecha) {
        if (!jornadaVigente.admiteCambios(fecha)) {
            throw new OperacionNoPermitidaException(
                    "La jornada de esa fecha ya está cerrada: el carro no se puede cambiar");
        }
    }
}
