package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.Proveedor;
import com.distribuidora.huevos.domain.repositories.ProveedorRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.ProveedorJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.ProveedorJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class ProveedorRepositoryImpl implements ProveedorRepository {

    private final ProveedorJpaRepository jpaRepository;

    public ProveedorRepositoryImpl(ProveedorJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Proveedor save(Proveedor p) {
        return toDomain(jpaRepository.save(toEntity(p)));
    }

    @Override
    public Optional<Proveedor> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Proveedor> findAll() {
        return jpaRepository.findAllByOrderByNombreAsc().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public boolean existsByNombre(String nombre) {
        return jpaRepository.existsByNombreIgnoreCase(nombre);
    }

    private ProveedorJpaEntity toEntity(Proveedor p) {
        ProveedorJpaEntity e = new ProveedorJpaEntity();
        e.setId(p.getId());
        e.setNombre(p.getNombre());
        e.setNotas(p.getNotas());
        e.setActivo(p.isActivo());
        e.setSaldo(p.getSaldo().getValor());
        e.setCreadoEn(p.getCreadoEn());
        return e;
    }

    private Proveedor toDomain(ProveedorJpaEntity e) {
        return new Proveedor(
                e.getId(), e.getNombre(), e.getNotas(), e.isActivo(), Dinero.de(e.getSaldo()), e.getCreadoEn());
    }
}
