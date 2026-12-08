package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.HojaLiquidacion;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HojaLiquidacionRepository {

    HojaLiquidacion save(HojaLiquidacion hoja);

    Optional<HojaLiquidacion> findByFecha(LocalDate fecha);

    /** La última hoja guardada antes de esa fecha (con la que se compara el total). */
    Optional<HojaLiquidacion> findUltimaAntesDe(LocalDate fecha);

    /** Fechas con hoja guardada, de la más reciente a la más antigua. */
    List<LocalDate> findFechas();
}
