package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.UbicacionJpaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UbicacionJpaRepository extends JpaRepository<UbicacionJpaEntity, Long> {

    List<UbicacionJpaEntity> findAllByOrderByNombreAsc();

    boolean existsByNombreIgnoreCase(String nombre);
}
