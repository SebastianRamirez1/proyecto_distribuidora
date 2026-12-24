package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.RegistrarMovimientoMenudaCommand;
import com.distribuidora.huevos.application.dto.response.MovimientoMenudaResponse;
import com.distribuidora.huevos.domain.entities.MovimientoMenuda;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MovimientoMenudaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monedas que entran a la menuda (un pago en monedas) o salen de ella (monedas cambiadas por
 * billetes): se registran y se borran solo con la jornada abierta o en cierre.
 */
@Service
@Transactional
public class MenudaService {

    private final MovimientoMenudaRepository movimientoRepository;
    private final JornadaVigente jornadaVigente;

    public MenudaService(MovimientoMenudaRepository movimientoRepository, JornadaVigente jornadaVigente) {
        this.movimientoRepository = movimientoRepository;
        this.jornadaVigente = jornadaVigente;
    }

    @Transactional(readOnly = true)
    public List<MovimientoMenudaResponse> consultar(LocalDate fecha) {
        return movimientoRepository.findByFecha(fecha).stream()
                .map(MovimientoMenudaResponse::de)
                .toList();
    }

    public MovimientoMenudaResponse registrar(LocalDate fecha, RegistrarMovimientoMenudaCommand command) {
        exigirEditable(fecha);
        MovimientoMenuda movimiento = MovimientoMenuda.nuevo(
                fecha, command.tipo(), command.lugar(), Dinero.de(command.monto()), command.nota());
        return MovimientoMenudaResponse.de(movimientoRepository.save(movimiento));
    }

    public void eliminar(Long id) {
        MovimientoMenuda movimiento = movimientoRepository
                .findById(id)
                .orElseThrow(
                        () -> new RecursoNoEncontradoException("Movimiento de monedas no encontrado con ID: " + id));
        exigirEditable(movimiento.fecha());
        movimientoRepository.deleteById(id);
    }

    private void exigirEditable(LocalDate fecha) {
        if (!jornadaVigente.admiteCambios(fecha)) {
            throw new OperacionNoPermitidaException("La jornada de esa fecha ya está cerrada: no se puede cambiar");
        }
    }
}
