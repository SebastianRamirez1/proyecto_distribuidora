package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.Ubicacion;
import java.util.List;
import java.util.Optional;

public interface UbicacionRepository {

    Ubicacion save(Ubicacion ubicacion);

    Optional<Ubicacion> findById(Long id);

    /** Todas las ubicaciones ordenadas por nombre. */
    List<Ubicacion> findAll();

    boolean existsByNombre(String nombre);
}
