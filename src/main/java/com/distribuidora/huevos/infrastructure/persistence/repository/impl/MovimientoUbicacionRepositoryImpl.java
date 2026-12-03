package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.MovimientoUbicacion;
import com.distribuidora.huevos.domain.repositories.MovimientoUbicacionRepository;
import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoUbicacionJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.MovimientoUbicacionJpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MovimientoUbicacionRepositoryImpl implements MovimientoUbicacionRepository {

    private final MovimientoUbicacionJpaRepository jpaRepository;

    public MovimientoUbicacionRepositoryImpl(MovimientoUbicacionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public MovimientoUbicacion save(MovimientoUbicacion m) {
        return toDomain(jpaRepository.save(toEntity(m)));
    }

    @Override
    public Optional<MovimientoUbicacion> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<MovimientoUbicacion> findByUbicacionId(Long ubicacionId) {
        return jpaRepository.findByUbicacionIdOrderByRegistradoEnDescIdDesc(ubicacionId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private MovimientoUbicacionJpaEntity toEntity(MovimientoUbicacion m) {
        MovimientoUbicacionJpaEntity e = new MovimientoUbicacionJpaEntity();
        e.setId(m.getId());
        e.setUbicacionId(m.getUbicacionId());
        e.setFecha(m.getFecha());
        e.setTipo(m.getTipo());
        e.setTipoProducto(m.getTipoProducto());
        e.setCantidad(m.getCantidad());
        e.setConBodega(m.isConBodega());
        e.setDescripcion(m.getDescripcion());
        e.setRegistradoEn(m.getRegistradoEn());
        return e;
    }

    private MovimientoUbicacion toDomain(MovimientoUbicacionJpaEntity e) {
        return new MovimientoUbicacion(
                e.getId(),
                e.getUbicacionId(),
                e.getFecha(),
                e.getTipo(),
                e.getTipoProducto(),
                e.getCantidad(),
                e.isConBodega(),
                e.getDescripcion(),
                e.getRegistradoEn());
    }
}
