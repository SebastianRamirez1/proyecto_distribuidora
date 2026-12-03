package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.BarrioRuta;
import java.util.List;
import java.util.Optional;

public interface BarrioRutaRepository {

    BarrioRuta save(BarrioRuta barrio);

    Optional<BarrioRuta> findById(Long id);

    /** Todos, ordenados por nombre. */
    List<BarrioRuta> findAll();

    boolean existsByNombre(String nombre);
}
