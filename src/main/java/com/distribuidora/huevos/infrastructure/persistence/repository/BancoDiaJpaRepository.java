package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.BancoDiaJpaEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BancoDiaJpaRepository extends JpaRepository<BancoDiaJpaEntity, Long> {

    Optional<BancoDiaJpaEntity> findByFecha(LocalDate fecha);

    Optional<BancoDiaJpaEntity> findFirstByFechaBeforeOrderByFechaDesc(LocalDate fecha);
}
