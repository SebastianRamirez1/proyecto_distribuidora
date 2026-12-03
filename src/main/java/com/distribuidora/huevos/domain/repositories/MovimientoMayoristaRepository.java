package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MovimientoMayoristaRepository {

    MovimientoMayorista save(MovimientoMayorista movimiento);

    Optional<MovimientoMayorista> findById(Long id);

    /** Movimientos del mayorista, del más reciente al más antiguo. */
    List<MovimientoMayorista> findByMayoristaId(Long mayoristaId);

    /** Movimientos de todos los mayoristas en la jornada indicada, en orden de registro. */
    List<MovimientoMayorista> findByFecha(LocalDate fecha);

    void deleteById(Long id);
}
