package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MovimientoProveedorRepository {

    MovimientoProveedor save(MovimientoProveedor movimiento);

    Optional<MovimientoProveedor> findById(Long id);

    /** Movimientos del proveedor, del más reciente al más antiguo. */
    List<MovimientoProveedor> findByProveedorId(Long proveedorId);

    /** Movimientos de todos los proveedores en la jornada indicada, en orden de registro. */
    List<MovimientoProveedor> findByFecha(LocalDate fecha);

    void deleteById(Long id);
}
