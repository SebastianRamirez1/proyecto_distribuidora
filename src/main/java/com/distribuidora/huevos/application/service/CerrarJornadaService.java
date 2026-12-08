package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.response.HojaLiquidacionResponse;
import com.distribuidora.huevos.application.dto.response.JornadaResponse;
import com.distribuidora.huevos.domain.entities.Jornada;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.JornadaRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CerrarJornadaService {

    private final JornadaRepository jornadaRepository;
    private final HojaLiquidacionService hojaLiquidacion;

    public CerrarJornadaService(JornadaRepository jornadaRepository, HojaLiquidacionService hojaLiquidacion) {
        this.jornadaRepository = jornadaRepository;
        this.hojaLiquidacion = hojaLiquidacion;
    }

    /**
     * Cierra definitivamente la jornada que está EN_CIERRE.
     * Llamar solo cuando ya no quedan ventas rezagadas de esa hoja.
     *
     * <p>Exige la hoja de liquidación guardada y al día (y con ella la ruta, el inventario y el banco):
     * un día cerrado ya no se puede corregir, y lo que no entró al banco se perdería para los días
     * siguientes.
     */
    public JornadaResponse ejecutar() {
        Jornada enCierre = jornadaRepository
                .findEnCierre()
                .orElseThrow(() -> new OperacionNoPermitidaException(
                        "No hay ninguna jornada en cierre para cerrar definitivamente."));

        validarHoja(hojaLiquidacion.consultar(enCierre.getFecha()));

        enCierre.cerrar();
        jornadaRepository.save(enCierre);

        return ObtenerJornadaActivaService.toResponse(enCierre);
    }

    private static void validarHoja(HojaLiquidacionResponse hoja) {
        if (!hoja.guardada()) {
            throw new OperacionNoPermitidaException(
                    "Antes de cerrar guarda la hoja de liquidación del día (con la ruta, el inventario y el banco)");
        }
        List<String> viejos = new ArrayList<>();
        if (hoja.revisar().contains(ConceptoHoja.INVENTARIO)) {
            viejos.add("la liquidación del inventario");
        }
        if (hoja.revisar().contains(ConceptoHoja.BANCO)) {
            viejos.add("el banco del día");
        }
        if (hoja.desactualizada() || !viejos.isEmpty()) {
            viejos.add("la hoja de liquidación");
            throw new OperacionNoPermitidaException(
                    "Hubo movimientos después de guardar. Antes de cerrar vuelve a guardar: "
                            + String.join(", ", viejos));
        }
    }
}
