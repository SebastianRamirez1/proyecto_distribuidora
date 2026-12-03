package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoProveedorJpaEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoProveedorJpaRepository extends JpaRepository<MovimientoProveedorJpaEntity, Long> {

    List<MovimientoProveedorJpaEntity> findByProveedorIdOrderByRegistradoEnDescIdDesc(Long proveedorId);

    List<MovimientoProveedorJpaEntity> findByFechaOrderByRegistradoEnAscIdAsc(LocalDate fecha);
}
