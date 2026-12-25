package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.Merma;
import com.distribuidora.huevos.domain.repositories.MermaRepository;
import com.distribuidora.huevos.infrastructure.persistence.entity.MermaJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.MermaJpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MermaRepositoryImpl implements MermaRepository {

    private final MermaJpaRepository jpaRepository;

    public MermaRepositoryImpl(MermaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Merma save(Merma merma) {
        MermaJpaEntity e = new MermaJpaEntity();
        e.setId(merma.id());
        e.setFecha(merma.fecha());
        e.setMotivo(merma.motivo());
        e.setTipoProducto(merma.tipoProducto());
        e.setCantidad(merma.cantidad());
        e.setUbicacionId(merma.ubicacionId());
        e.setNota(merma.nota());
        e.setRegistradaEn(merma.registradaEn());
        return toDomain(jpaRepository.save(e));
    }

    @Override
    public Optional<Merma> findById(Long id) {
        return jpaRepository.findById(id).map(MermaRepositoryImpl::toDomain);
    }

    @Override
    public List<Merma> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFechaOrderByIdAsc(fecha).stream()
                .map(MermaRepositoryImpl::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private static Merma toDomain(MermaJpaEntity e) {
        return new Merma(
                e.getId(),
                e.getFecha(),
                e.getTipoProducto(),
                e.getCantidad(),
                e.getMotivo(),
                e.getUbicacionId(),
                e.getNota(),
                e.getRegistradaEn());
    }
}
