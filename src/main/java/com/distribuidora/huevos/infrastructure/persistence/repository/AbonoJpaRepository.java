package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.AbonoJpaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AbonoJpaRepository extends JpaRepository<AbonoJpaEntity, Long> {

    List<AbonoJpaEntity> findByClienteIdOrderByFechaDesc(Long clienteId);

    void deleteByClienteId(Long clienteId);
}
