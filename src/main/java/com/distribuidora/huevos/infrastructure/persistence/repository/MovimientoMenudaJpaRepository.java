package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoMenudaJpaEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoMenudaJpaRepository extends JpaRepository<MovimientoMenudaJpaEntity, Long> {

    List<MovimientoMenudaJpaEntity> findByFechaOrderByRegistradoEnAscIdAsc(LocalDate fecha);
}
