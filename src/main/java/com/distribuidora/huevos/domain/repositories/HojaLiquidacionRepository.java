package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.HojaLiquidacion;
import java.time.LocalDate;
import java.util.Optional;

public interface HojaLiquidacionRepository {

    HojaLiquidacion save(HojaLiquidacion hoja);

    Optional<HojaLiquidacion> findByFecha(LocalDate fecha);

    /** La última hoja guardada antes de esa fecha (con la que se compara el total). */
    Optional<HojaLiquidacion> findUltimaAntesDe(LocalDate fecha);
}
