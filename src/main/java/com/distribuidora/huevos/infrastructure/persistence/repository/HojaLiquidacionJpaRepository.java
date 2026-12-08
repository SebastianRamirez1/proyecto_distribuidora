package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.HojaLiquidacionJpaEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface HojaLiquidacionJpaRepository extends JpaRepository<HojaLiquidacionJpaEntity, Long> {

    Optional<HojaLiquidacionJpaEntity> findByFecha(LocalDate fecha);

    Optional<HojaLiquidacionJpaEntity> findFirstByFechaBeforeOrderByFechaDesc(LocalDate fecha);

    @Query("select h.fecha from HojaLiquidacionJpaEntity h order by h.fecha desc")
    List<LocalDate> findFechas();
}
