package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.Gasto;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GastoRepository {

    Gasto save(Gasto gasto);

    Optional<Gasto> findById(Long id);

    /** Gastos de la jornada, del más antiguo al más reciente. */
    List<Gasto> findByFecha(LocalDate fecha);

    void deleteById(Long id);
}
