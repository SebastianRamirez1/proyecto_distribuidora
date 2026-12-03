package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.LiquidacionInventarioJpaEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiquidacionInventarioJpaRepository extends JpaRepository<LiquidacionInventarioJpaEntity, Long> {

    Optional<LiquidacionInventarioJpaEntity> findByFecha(LocalDate fecha);

    Optional<LiquidacionInventarioJpaEntity> findFirstByFechaBeforeOrderByFechaDesc(LocalDate fecha);
}
