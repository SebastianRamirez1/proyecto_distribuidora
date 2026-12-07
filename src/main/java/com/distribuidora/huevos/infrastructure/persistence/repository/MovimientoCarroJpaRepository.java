package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoCarroJpaEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoCarroJpaRepository extends JpaRepository<MovimientoCarroJpaEntity, Long> {

    List<MovimientoCarroJpaEntity> findByFechaOrderByRegistradoEnAscIdAsc(LocalDate fecha);
}
