package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.Gasto;
import com.distribuidora.huevos.domain.repositories.GastoRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.GastoJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.GastoJpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class GastoRepositoryImpl implements GastoRepository {

    private final GastoJpaRepository jpaRepository;

    public GastoRepositoryImpl(GastoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Gasto save(Gasto gasto) {
        return toDomain(jpaRepository.save(toEntity(gasto)));
    }

    @Override
    public Optional<Gasto> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Gasto> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFechaOrderByRegistradoEnAsc(fecha).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private GastoJpaEntity toEntity(Gasto g) {
        GastoJpaEntity e = new GastoJpaEntity();
        e.setId(g.getId());
        e.setFecha(g.getFecha());
        e.setConcepto(g.getConcepto());
        e.setMonto(g.getMonto().getValor());
        e.setRegistradoEn(g.getRegistradoEn());
        return e;
    }

    private Gasto toDomain(GastoJpaEntity e) {
        return new Gasto(e.getId(), e.getFecha(), e.getConcepto(), Dinero.de(e.getMonto()), e.getRegistradoEn());
    }
}
