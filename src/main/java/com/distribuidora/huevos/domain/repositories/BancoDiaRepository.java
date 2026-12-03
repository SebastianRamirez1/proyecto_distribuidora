package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.BancoDia;
import java.time.LocalDate;
import java.util.Optional;

public interface BancoDiaRepository {

    BancoDia save(BancoDia banco);

    Optional<BancoDia> findByFecha(LocalDate fecha);

    /** La última hoja de banco guardada antes de esa fecha (su saldo final es el saldo anterior). */
    Optional<BancoDia> findUltimoAntesDe(LocalDate fecha);
}
