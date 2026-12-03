package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoProveedorJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.MovimientoProveedorJpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MovimientoProveedorRepositoryImpl implements MovimientoProveedorRepository {

    private final MovimientoProveedorJpaRepository jpaRepository;

    public MovimientoProveedorRepositoryImpl(MovimientoProveedorJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public MovimientoProveedor save(MovimientoProveedor m) {
        return toDomain(jpaRepository.save(toEntity(m)));
    }

    @Override
    public Optional<MovimientoProveedor> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<MovimientoProveedor> findByProveedorId(Long proveedorId) {
        return jpaRepository.findByProveedorIdOrderByRegistradoEnDescIdDesc(proveedorId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<MovimientoProveedor> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFechaOrderByRegistradoEnAscIdAsc(fecha).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private MovimientoProveedorJpaEntity toEntity(MovimientoProveedor m) {
        MovimientoProveedorJpaEntity e = new MovimientoProveedorJpaEntity();
        e.setId(m.getId());
        e.setProveedorId(m.getProveedorId());
        e.setFecha(m.getFecha());
        e.setTipo(m.getTipo());
        e.setMonto(m.getMonto().getValor());
        e.setDesdeBanco(m.isDesdeBanco());
        e.setDescripcion(m.getDescripcion());
        e.setRegistradoEn(m.getRegistradoEn());
        return e;
    }

    private MovimientoProveedor toDomain(MovimientoProveedorJpaEntity e) {
        return new MovimientoProveedor(
                e.getId(),
                e.getProveedorId(),
                e.getFecha(),
                e.getTipo(),
                Dinero.de(e.getMonto()),
                e.isDesdeBanco(),
                e.getDescripcion(),
                e.getRegistradoEn());
    }
}
