package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import java.time.LocalDate;
import java.util.Optional;

public interface LiquidacionInventarioRepository {

    LiquidacionInventario save(LiquidacionInventario liquidacion);

    Optional<LiquidacionInventario> findByFecha(LocalDate fecha);

    /** La liquidación guardada más reciente anterior a la fecha (para proponer sus precios). */
    Optional<LiquidacionInventario> findUltimaAntesDe(LocalDate fecha);
}
