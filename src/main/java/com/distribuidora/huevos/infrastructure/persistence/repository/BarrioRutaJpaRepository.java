package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.BarrioRutaJpaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BarrioRutaJpaRepository extends JpaRepository<BarrioRutaJpaEntity, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    List<BarrioRutaJpaEntity> findAllByOrderByNombreAsc();
}
