package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.HojaLiquidacionJpaEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HojaLiquidacionJpaRepository extends JpaRepository<HojaLiquidacionJpaEntity, Long> {

    Optional<HojaLiquidacionJpaEntity> findByFecha(LocalDate fecha);

    Optional<HojaLiquidacionJpaEntity> findFirstByFechaBeforeOrderByFechaDesc(LocalDate fecha);
}
