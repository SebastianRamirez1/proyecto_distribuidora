package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.response.GastoResponse;
import com.distribuidora.huevos.domain.repositories.GastoRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultarGastosService {

    private final GastoRepository gastoRepository;

    public ConsultarGastosService(GastoRepository gastoRepository) {
        this.gastoRepository = gastoRepository;
    }

    public List<GastoResponse> ejecutar(LocalDate fecha) {
        return gastoRepository.findByFecha(fecha).stream()
                .map(GastoResponse::de)
                .toList();
    }
}
