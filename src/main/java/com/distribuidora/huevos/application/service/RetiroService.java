package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.RegistrarRetiroCommand;
import com.distribuidora.huevos.application.dto.response.RetiroResponse;
import com.distribuidora.huevos.domain.entities.Retiro;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.RetiroRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Retiros y otros pagos del dueño: se registran y se borran solo con la jornada abierta o en cierre. */
@Service
@Transactional
public class RetiroService {

    private final RetiroRepository retiroRepository;
    private final JornadaVigente jornadaVigente;

    public RetiroService(RetiroRepository retiroRepository, JornadaVigente jornadaVigente) {
        this.retiroRepository = retiroRepository;
        this.jornadaVigente = jornadaVigente;
    }

    @Transactional(readOnly = true)
    public List<RetiroResponse> consultar(LocalDate fecha) {
        return retiroRepository.findByFecha(fecha).stream()
                .map(RetiroResponse::de)
                .toList();
    }

    public RetiroResponse registrar(LocalDate fecha, RegistrarRetiroCommand command) {
        exigirEditable(fecha);
        Retiro retiro = Retiro.nuevo(fecha, command.origen(), command.concepto(), Dinero.de(command.monto()));
        return RetiroResponse.de(retiroRepository.save(retiro));
    }

    public void eliminar(Long id) {
        Retiro retiro = retiroRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Retiro no encontrado con ID: " + id));
        exigirEditable(retiro.getFecha());
        retiroRepository.deleteById(id);
    }

    private void exigirEditable(LocalDate fecha) {
        if (!jornadaVigente.admiteCambios(fecha)) {
            throw new OperacionNoPermitidaException("La jornada de esa fecha ya está cerrada: no se puede cambiar");
        }
    }
}
