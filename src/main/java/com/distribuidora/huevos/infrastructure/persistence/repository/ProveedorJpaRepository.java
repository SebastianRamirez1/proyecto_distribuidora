package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.ProveedorJpaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProveedorJpaRepository extends JpaRepository<ProveedorJpaEntity, Long> {

    List<ProveedorJpaEntity> findAllByOrderByNombreAsc();

    boolean existsByNombreIgnoreCase(String nombre);
}
