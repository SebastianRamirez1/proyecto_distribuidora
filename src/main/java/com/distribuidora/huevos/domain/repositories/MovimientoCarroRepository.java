package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.MovimientoCarro;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MovimientoCarroRepository {

    MovimientoCarro save(MovimientoCarro movimiento);

    Optional<MovimientoCarro> findById(Long id);

    /** Cargas y devoluciones de esa jornada, en el orden en que se registraron. */
    List<MovimientoCarro> findByFecha(LocalDate fecha);

    void deleteById(Long id);
}
