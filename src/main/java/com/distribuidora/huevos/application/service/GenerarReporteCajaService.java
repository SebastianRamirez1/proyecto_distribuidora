package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.response.ReporteCajaResponse;
import com.distribuidora.huevos.domain.entities.Caja;
import com.distribuidora.huevos.domain.entities.Gasto;
import com.distribuidora.huevos.domain.repositories.CajaRepository;
import com.distribuidora.huevos.domain.repositories.GastoRepository;
import com.distribuidora.huevos.domain.repositories.VentaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GenerarReporteCajaService {

    private final CajaRepository cajaRepository;
    private final VentaRepository ventaRepository;
    private final GastoRepository gastoRepository;

    public GenerarReporteCajaService(
            CajaRepository cajaRepository, VentaRepository ventaRepository, GastoRepository gastoRepository) {
        this.cajaRepository = cajaRepository;
        this.ventaRepository = ventaRepository;
        this.gastoRepository = gastoRepository;
    }

    public ReporteCajaResponse ejecutar(LocalDate fecha) {
        BigDecimal ganancia = ventaRepository.calcularGananciaPorFecha(fecha);
        ReporteCajaResponse response = cajaRepository
                .findByFecha(fecha)
                .map(caja -> toResponse(caja, ganancia))
                .orElse(cajaVacia(fecha));
        // Los gastos del día se pagan con el efectivo de la bodega: el efectivo neto es lo que queda
        BigDecimal gastos = gastoRepository.findByFecha(fecha).stream()
                .map(Gasto::getMonto)
                .map(m -> m.getValor())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        response.setTotalGastos(gastos);
        response.setEfectivoNeto(response.getTotalEfectivo().subtract(gastos));
        return response;
    }

    private ReporteCajaResponse toResponse(Caja caja, BigDecimal totalGanancia) {
        ReporteCajaResponse response = new ReporteCajaResponse();
        response.setFecha(caja.getFecha());
        response.setTotalEfectivo(caja.getTotalEfectivo().getValor());
        response.setTotalTransferencia(caja.getTotalTransferencia().getValor());
        response.setTotalFiado(caja.getTotalFiado().getValor());
        response.setTotalAbonos(caja.getTotalAbonos().getValor());
        response.setTotalCobrado(caja.calcularTotalCobrado().getValor());
        response.setTotalGanancia(totalGanancia);
        return response;
    }

    private ReporteCajaResponse cajaVacia(LocalDate fecha) {
        ReporteCajaResponse response = new ReporteCajaResponse();
        response.setFecha(fecha);
        response.setTotalEfectivo(BigDecimal.ZERO);
        response.setTotalTransferencia(BigDecimal.ZERO);
        response.setTotalFiado(BigDecimal.ZERO);
        response.setTotalAbonos(BigDecimal.ZERO);
        response.setTotalCobrado(BigDecimal.ZERO);
        response.setTotalGanancia(BigDecimal.ZERO);
        return response;
    }
}
