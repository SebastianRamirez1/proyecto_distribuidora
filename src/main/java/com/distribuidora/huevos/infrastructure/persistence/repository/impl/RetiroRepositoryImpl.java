package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.Retiro;
import com.distribuidora.huevos.domain.repositories.RetiroRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.RetiroJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.RetiroJpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class RetiroRepositoryImpl implements RetiroRepository {

    private final RetiroJpaRepository jpaRepository;

    public RetiroRepositoryImpl(RetiroJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Retiro save(Retiro r) {
        return toDomain(jpaRepository.save(toEntity(r)));
    }

    @Override
    public Optional<Retiro> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Retiro> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFechaOrderByRegistradoEnAscIdAsc(fecha).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private RetiroJpaEntity toEntity(Retiro r) {
        RetiroJpaEntity e = new RetiroJpaEntity();
        e.setId(r.getId());
        e.setFecha(r.getFecha());
        e.setOrigen(r.getOrigen());
        e.setConcepto(r.getConcepto());
        e.setMonto(r.getMonto().getValor());
        e.setRegistradoEn(r.getRegistradoEn());
        return e;
    }

    private Retiro toDomain(RetiroJpaEntity e) {
        return new Retiro(
                e.getId(), e.getFecha(), e.getOrigen(), e.getConcepto(), Dinero.de(e.getMonto()), e.getRegistradoEn());
    }
}
