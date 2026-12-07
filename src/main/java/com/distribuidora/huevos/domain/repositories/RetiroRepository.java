package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.Retiro;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RetiroRepository {

    Retiro save(Retiro retiro);

    Optional<Retiro> findById(Long id);

    /** Retiros de la jornada, del más antiguo al más reciente. */
    List<Retiro> findByFecha(LocalDate fecha);

    void deleteById(Long id);
}
