package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.CierreRutaJpaEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CierreRutaJpaRepository extends JpaRepository<CierreRutaJpaEntity, Long> {

    Optional<CierreRutaJpaEntity> findByFecha(LocalDate fecha);

    Optional<CierreRutaJpaEntity> findFirstByFechaBeforeOrderByFechaDesc(LocalDate fecha);
}
