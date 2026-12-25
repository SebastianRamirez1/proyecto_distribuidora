package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.MovimientoMenuda;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MovimientoMenudaRepository {

    MovimientoMenuda save(MovimientoMenuda movimiento);

    Optional<MovimientoMenuda> findById(Long id);

    /** Movimientos de la jornada, del más antiguo al más reciente. */
    List<MovimientoMenuda> findByFecha(LocalDate fecha);

    void deleteById(Long id);
}
