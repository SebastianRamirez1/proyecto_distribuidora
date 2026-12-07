package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.RetiroJpaEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RetiroJpaRepository extends JpaRepository<RetiroJpaEntity, Long> {

    List<RetiroJpaEntity> findByFechaOrderByRegistradoEnAscIdAsc(LocalDate fecha);
}
