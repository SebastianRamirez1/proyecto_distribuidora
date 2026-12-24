package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.MermaJpaEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MermaJpaRepository extends JpaRepository<MermaJpaEntity, Long> {

    List<MermaJpaEntity> findByFechaOrderByIdAsc(LocalDate fecha);
}
