package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.PrecioCostoJpaEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrecioCostoJpaRepository extends JpaRepository<PrecioCostoJpaEntity, Long> {
    Optional<PrecioCostoJpaEntity> findFirstByOrderByIdAsc();
}
