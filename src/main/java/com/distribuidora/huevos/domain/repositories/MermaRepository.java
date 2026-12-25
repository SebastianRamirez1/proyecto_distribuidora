package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.Merma;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MermaRepository {

    Merma save(Merma merma);

    Optional<Merma> findById(Long id);

    /** Del día, en orden de registro. */
    List<Merma> findByFecha(LocalDate fecha);

    void deleteById(Long id);
}
