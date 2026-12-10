package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.EntradaInventario;
import com.distribuidora.huevos.domain.repositories.EntradaInventarioRepository;
import com.distribuidora.huevos.infrastructure.persistence.entity.EntradaInventarioJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.EntradaInventarioJpaRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class EntradaInventarioRepositoryImpl implements EntradaInventarioRepository {

    private final EntradaInventarioJpaRepository jpaRepository;

    public EntradaInventarioRepositoryImpl(EntradaInventarioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public EntradaInventario save(EntradaInventario entrada) {
        EntradaInventarioJpaEntity e = new EntradaInventarioJpaEntity();
        e.setId(entrada.id());
        e.setFecha(entrada.fecha());
        e.setTipoProducto(entrada.tipoProducto());
        e.setCantidad(entrada.cantidad());
        e.setRegistradoEn(entrada.registradoEn());
        return toDomain(jpaRepository.save(e));
    }

    @Override
    public List<EntradaInventario> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFechaOrderByIdAsc(fecha).stream()
                .map(EntradaInventarioRepositoryImpl::toDomain)
                .toList();
    }

    private static EntradaInventario toDomain(EntradaInventarioJpaEntity e) {
        return new EntradaInventario(
                e.getId(), e.getFecha(), e.getTipoProducto(), e.getCantidad(), e.getRegistradoEn());
    }
}
