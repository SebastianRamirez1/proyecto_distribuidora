package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.MovimientoUbicacion;
import java.util.List;
import java.util.Optional;

public interface MovimientoUbicacionRepository {

    MovimientoUbicacion save(MovimientoUbicacion movimiento);

    Optional<MovimientoUbicacion> findById(Long id);

    /** Movimientos de la ubicación, del más reciente al más antiguo. */
    List<MovimientoUbicacion> findByUbicacionId(Long ubicacionId);

    void deleteById(Long id);
}
