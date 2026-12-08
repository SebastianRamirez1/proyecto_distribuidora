package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.InventarioJpaEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface InventarioJpaRepository extends JpaRepository<InventarioJpaEntity, Long> {
    /** Siempre retorna la misma fila (la de menor id) — evita ambigüedad si hubiera duplicados. */
    Optional<InventarioJpaEntity> findFirstByOrderByIdAsc();

    /** La misma fila, bloqueada para escribir ({@code SELECT ... FOR UPDATE}) hasta el fin de la transacción. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InventarioJpaEntity> findTopByOrderByIdAsc();
}
