package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.MovimientoMenuda;
import com.distribuidora.huevos.domain.repositories.MovimientoMenudaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.MovimientoMenudaJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.MovimientoMenudaJpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MovimientoMenudaRepositoryImpl implements MovimientoMenudaRepository {

    private final MovimientoMenudaJpaRepository jpaRepository;

    public MovimientoMenudaRepositoryImpl(MovimientoMenudaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public MovimientoMenuda save(MovimientoMenuda m) {
        MovimientoMenudaJpaEntity e = new MovimientoMenudaJpaEntity();
        e.setId(m.id());
        e.setFecha(m.fecha());
        e.setTipo(m.tipo());
        e.setLugar(m.lugar());
        e.setMonto(m.monto().getValor());
        e.setNota(m.nota());
        e.setRegistradoEn(m.registradoEn());
        return toDomain(jpaRepository.save(e));
    }

    @Override
    public Optional<MovimientoMenuda> findById(Long id) {
        return jpaRepository.findById(id).map(MovimientoMenudaRepositoryImpl::toDomain);
    }

    @Override
    public List<MovimientoMenuda> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFechaOrderByRegistradoEnAscIdAsc(fecha).stream()
                .map(MovimientoMenudaRepositoryImpl::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private static MovimientoMenuda toDomain(MovimientoMenudaJpaEntity e) {
        return new MovimientoMenuda(
                e.getId(),
                e.getFecha(),
                e.getTipo(),
                e.getLugar(),
                Dinero.de(e.getMonto()),
                e.getNota(),
                e.getRegistradoEn());
    }
}
