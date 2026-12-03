package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.CierreRuta;
import java.time.LocalDate;
import java.util.Optional;

public interface CierreRutaRepository {

    CierreRuta save(CierreRuta cierre);

    Optional<CierreRuta> findByFecha(LocalDate fecha);

    /** El último cierre guardado antes de esa fecha (para arrastrar los fiados). */
    Optional<CierreRuta> findUltimoAntesDe(LocalDate fecha);
}
