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

    /** Lo que quedó en el carro «para mañana» el último día con movimientos antes de esa fecha. */
    List<MovimientoCarro> findParaSiguienteAntesDe(LocalDate fecha);

    /** Hay movimientos del carro después de esa fecha (su «para mañana» ya se usó). */
    boolean existeDespuesDe(LocalDate fecha);

    void deleteById(Long id);
}
