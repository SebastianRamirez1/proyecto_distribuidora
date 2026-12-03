package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoMayoristaJpaEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoMayoristaJpaRepository extends JpaRepository<MovimientoMayoristaJpaEntity, Long> {

    List<MovimientoMayoristaJpaEntity> findByMayoristaIdOrderByRegistradoEnDescIdDesc(Long mayoristaId);

    List<MovimientoMayoristaJpaEntity> findByFechaOrderByRegistradoEnAscIdAsc(LocalDate fecha);
}
