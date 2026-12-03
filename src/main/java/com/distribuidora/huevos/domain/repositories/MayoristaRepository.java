package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.Mayorista;
import java.util.List;
import java.util.Optional;

public interface MayoristaRepository {

    Mayorista save(Mayorista mayorista);

    Optional<Mayorista> findById(Long id);

    /** Todos los mayoristas ordenados por nombre. */
    List<Mayorista> findAll();

    boolean existsByNombre(String nombre);
}
