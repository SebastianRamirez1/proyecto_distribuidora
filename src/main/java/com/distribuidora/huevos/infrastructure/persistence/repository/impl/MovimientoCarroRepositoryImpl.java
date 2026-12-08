package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.MovimientoCarro;
import com.distribuidora.huevos.domain.repositories.MovimientoCarroRepository;
import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoCarroJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.MovimientoCarroJpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MovimientoCarroRepositoryImpl implements MovimientoCarroRepository {

    private final MovimientoCarroJpaRepository jpaRepository;

    public MovimientoCarroRepositoryImpl(MovimientoCarroJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public MovimientoCarro save(MovimientoCarro m) {
        return toDomain(jpaRepository.save(toEntity(m)));
    }

    @Override
    public Optional<MovimientoCarro> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<MovimientoCarro> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFechaOrderByRegistradoEnAscIdAsc(fecha).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<MovimientoCarro> findParaSiguienteAntesDe(LocalDate fecha) {
        return jpaRepository
                .findFirstByFechaLessThanOrderByFechaDesc(fecha)
                .map(ultimo -> jpaRepository.findByFechaAndParaSiguienteTrueOrderByIdAsc(ultimo.getFecha()).stream()
                        .map(this::toDomain)
                        .toList())
                .orElse(List.of());
    }

    @Override
    public boolean existeDespuesDe(LocalDate fecha) {
        return jpaRepository.existsByFechaGreaterThan(fecha);
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private MovimientoCarroJpaEntity toEntity(MovimientoCarro m) {
        MovimientoCarroJpaEntity e = new MovimientoCarroJpaEntity();
        e.setId(m.getId());
        e.setFecha(m.getFecha());
        e.setTipo(m.getTipo());
        e.setUbicacionId(m.getUbicacionId());
        e.setTipoProducto(m.getTipoProducto());
        e.setCantidad(m.getCantidad());
        e.setParaSiguiente(m.isParaSiguiente());
        e.setRegistradoEn(m.getRegistradoEn());
        return e;
    }

    private MovimientoCarro toDomain(MovimientoCarroJpaEntity e) {
        return new MovimientoCarro(
                e.getId(),
                e.getFecha(),
                e.getTipo(),
                e.getUbicacionId(),
                e.getTipoProducto(),
                e.getCantidad(),
                e.isParaSiguiente(),
                e.getRegistradoEn());
    }
}
