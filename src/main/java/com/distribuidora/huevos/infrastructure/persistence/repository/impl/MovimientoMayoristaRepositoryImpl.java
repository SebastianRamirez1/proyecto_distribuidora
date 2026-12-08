package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoMayoristaJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.MovimientoMayoristaJpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MovimientoMayoristaRepositoryImpl implements MovimientoMayoristaRepository {

    private final MovimientoMayoristaJpaRepository jpaRepository;

    public MovimientoMayoristaRepositoryImpl(MovimientoMayoristaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public MovimientoMayorista save(MovimientoMayorista m) {
        return toDomain(jpaRepository.save(toEntity(m)));
    }

    @Override
    public Optional<MovimientoMayorista> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<MovimientoMayorista> findByMayoristaId(Long mayoristaId) {
        return jpaRepository.findByMayoristaIdOrderByRegistradoEnDescIdDesc(mayoristaId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<MovimientoMayorista> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFechaOrderByRegistradoEnAscIdAsc(fecha).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private MovimientoMayoristaJpaEntity toEntity(MovimientoMayorista m) {
        MovimientoMayoristaJpaEntity e = new MovimientoMayoristaJpaEntity();
        e.setId(m.getId());
        e.setMayoristaId(m.getMayoristaId());
        e.setFecha(m.getFecha());
        e.setTipo(m.getTipo());
        e.setTipoProducto(m.getTipoProducto());
        e.setCantidad(m.getCantidad());
        e.setPrecioUnitario(
                m.getPrecioUnitario() == null ? null : m.getPrecioUnitario().getValor());
        e.setMonto(m.getMonto().getValor());
        e.setMedioPago(m.getMedioPago());
        e.setDescripcion(m.getDescripcion());
        e.setUbicacionId(m.getUbicacionId());
        e.setRegistradoEn(m.getRegistradoEn());
        return e;
    }

    private MovimientoMayorista toDomain(MovimientoMayoristaJpaEntity e) {
        return new MovimientoMayorista(
                e.getId(),
                e.getMayoristaId(),
                e.getFecha(),
                e.getTipo(),
                e.getTipoProducto(),
                e.getCantidad(),
                e.getPrecioUnitario() == null ? null : Dinero.de(e.getPrecioUnitario()),
                Dinero.de(e.getMonto()),
                e.getMedioPago(),
                e.getDescripcion(),
                e.getUbicacionId(),
                e.getRegistradoEn());
    }
}
