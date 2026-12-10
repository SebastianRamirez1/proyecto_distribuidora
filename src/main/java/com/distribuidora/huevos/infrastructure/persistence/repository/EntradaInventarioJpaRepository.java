package com.distribuidora.huevos.infrastructure.persistence.repository;

import com.distribuidora.huevos.infrastructure.persistence.entity.EntradaInventarioJpaEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntradaInventarioJpaRepository extends JpaRepository<EntradaInventarioJpaEntity, Long> {

    List<EntradaInventarioJpaEntity> findByFechaOrderByIdAsc(LocalDate fecha);
}
