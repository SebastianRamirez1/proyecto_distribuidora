package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoUbicacionJpaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoUbicacionJpaRepository extends JpaRepository<MovimientoUbicacionJpaEntity, Long> {

    List<MovimientoUbicacionJpaEntity> findByUbicacionIdOrderByRegistradoEnDescIdDesc(Long ubicacionId);
}
