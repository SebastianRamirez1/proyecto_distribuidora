package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.BarrioRuta;
import com.distribuidora.huevos.domain.repositories.BarrioRutaRepository;
import com.distribuidora.huevos.infrastructure.persistence.entity.BarrioRutaJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.BarrioRutaJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class BarrioRutaRepositoryImpl implements BarrioRutaRepository {

    private final BarrioRutaJpaRepository jpaRepository;

    public BarrioRutaRepositoryImpl(BarrioRutaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public BarrioRuta save(BarrioRuta barrio) {
        BarrioRutaJpaEntity e = new BarrioRutaJpaEntity();
        e.setId(barrio.getId());
        e.setNombre(barrio.getNombre());
        e.setActivo(barrio.isActivo());
        return toDomain(jpaRepository.save(e));
    }

    @Override
    public Optional<BarrioRuta> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<BarrioRuta> findAll() {
        return jpaRepository.findAllByOrderByNombreAsc().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public boolean existsByNombre(String nombre) {
        return jpaRepository.existsByNombreIgnoreCase(nombre);
    }

    private BarrioRuta toDomain(BarrioRutaJpaEntity e) {
        return new BarrioRuta(e.getId(), e.getNombre(), e.isActivo());
    }
}
