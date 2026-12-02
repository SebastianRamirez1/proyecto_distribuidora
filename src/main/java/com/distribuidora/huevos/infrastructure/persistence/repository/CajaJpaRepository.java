package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.CajaJpaEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CajaJpaRepository extends JpaRepository<CajaJpaEntity, Long> {

    Optional<CajaJpaEntity> findByFecha(LocalDate fecha);
}
