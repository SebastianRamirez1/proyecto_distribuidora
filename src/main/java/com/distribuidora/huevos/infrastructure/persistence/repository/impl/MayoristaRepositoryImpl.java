package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.Mayorista;
import com.distribuidora.huevos.domain.repositories.MayoristaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.MayoristaJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.MayoristaJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MayoristaRepositoryImpl implements MayoristaRepository {

    private final MayoristaJpaRepository jpaRepository;

    public MayoristaRepositoryImpl(MayoristaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Mayorista save(Mayorista m) {
        return toDomain(jpaRepository.save(toEntity(m)));
    }

    @Override
    public Optional<Mayorista> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Mayorista> findAll() {
        return jpaRepository.findAllByOrderByNombreAsc().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public boolean existsByNombre(String nombre) {
        return jpaRepository.existsByNombreIgnoreCase(nombre);
    }

    private MayoristaJpaEntity toEntity(Mayorista m) {
        MayoristaJpaEntity e = new MayoristaJpaEntity();
        e.setId(m.getId());
        e.setNombre(m.getNombre());
        e.setNotas(m.getNotas());
        e.setActivo(m.isActivo());
        e.setSaldo(m.getSaldo().getValor());
        e.setCreadoEn(m.getCreadoEn());
        return e;
    }

    private Mayorista toDomain(MayoristaJpaEntity e) {
        return new Mayorista(
                e.getId(), e.getNombre(), e.getNotas(), e.isActivo(), Dinero.de(e.getSaldo()), e.getCreadoEn());
    }
}
