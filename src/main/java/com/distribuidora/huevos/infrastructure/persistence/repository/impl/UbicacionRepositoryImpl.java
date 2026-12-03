package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import com.distribuidora.huevos.infrastructure.persistence.entity.UbicacionJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.UbicacionJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class UbicacionRepositoryImpl implements UbicacionRepository {

    private final UbicacionJpaRepository jpaRepository;

    public UbicacionRepositoryImpl(UbicacionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Ubicacion save(Ubicacion u) {
        return toDomain(jpaRepository.save(toEntity(u)));
    }

    @Override
    public Optional<Ubicacion> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Ubicacion> findAll() {
        return jpaRepository.findAllByOrderByNombreAsc().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public boolean existsByNombre(String nombre) {
        return jpaRepository.existsByNombreIgnoreCase(nombre);
    }

    private UbicacionJpaEntity toEntity(Ubicacion u) {
        UbicacionJpaEntity e = new UbicacionJpaEntity();
        e.setId(u.getId());
        e.setNombre(u.getNombre());
        e.setActiva(u.isActiva());
        e.setStockExtra(u.getStockExtra());
        e.setStockAA(u.getStockAA());
        e.setStockA(u.getStockA());
        e.setStockB(u.getStockB());
        return e;
    }

    private Ubicacion toDomain(UbicacionJpaEntity e) {
        return new Ubicacion(
                e.getId(),
                e.getNombre(),
                e.isActiva(),
                e.getStockExtra(),
                e.getStockAA(),
                e.getStockA(),
                e.getStockB());
    }
}
