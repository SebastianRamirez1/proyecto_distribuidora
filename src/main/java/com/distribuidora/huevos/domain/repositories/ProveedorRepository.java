package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.Proveedor;
import java.util.List;
import java.util.Optional;

public interface ProveedorRepository {

    Proveedor save(Proveedor proveedor);

    Optional<Proveedor> findById(Long id);

    /** Todos los proveedores ordenados por nombre. */
    List<Proveedor> findAll();

    boolean existsByNombre(String nombre);
}
