package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.MayoristaJpaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MayoristaJpaRepository extends JpaRepository<MayoristaJpaEntity, Long> {

    List<MayoristaJpaEntity> findAllByOrderByNombreAsc();

    boolean existsByNombreIgnoreCase(String nombre);
}
