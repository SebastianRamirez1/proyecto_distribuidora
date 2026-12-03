package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.RegistrarGastoCommand;
import com.distribuidora.huevos.application.dto.response.GastoResponse;
import com.distribuidora.huevos.domain.entities.Gasto;
import com.distribuidora.huevos.domain.repositories.GastoRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra un gasto pagado con el efectivo de la bodega en la jornada activa (o en la indicada). */
@Service
@Transactional
public class RegistrarGastoService {

    private final GastoRepository gastoRepository;
    private final JornadaVigente jornadaVigente;

    public RegistrarGastoService(GastoRepository gastoRepository, JornadaVigente jornadaVigente) {
        this.gastoRepository = gastoRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public GastoResponse ejecutar(RegistrarGastoCommand command) {
        LocalDate fecha = jornadaVigente.fechaParaRegistrar(command.getJornadaId());
        Gasto gasto = Gasto.nuevo(fecha, command.getConcepto(), Dinero.de(command.getMonto()));
        return GastoResponse.de(gastoRepository.save(gasto));
    }
}
