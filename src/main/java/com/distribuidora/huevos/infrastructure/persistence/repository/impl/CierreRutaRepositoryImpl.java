package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.CierreRuta;
import com.distribuidora.huevos.domain.repositories.CierreRutaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.FiadoBarrio;
import com.distribuidora.huevos.infrastructure.persistence.entity.CierreRutaJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.CierreRutaJpaRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class CierreRutaRepositoryImpl implements CierreRutaRepository {

    private final CierreRutaJpaRepository jpaRepository;

    public CierreRutaRepositoryImpl(CierreRutaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public CierreRuta save(CierreRuta cierre) {
        return toDomain(jpaRepository.save(toEntity(cierre)));
    }

    @Override
    public Optional<CierreRuta> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFecha(fecha).map(this::toDomain);
    }

    @Override
    public Optional<CierreRuta> findUltimoAntesDe(LocalDate fecha) {
        return jpaRepository.findFirstByFechaBeforeOrderByFechaDesc(fecha).map(this::toDomain);
    }

    private CierreRutaJpaEntity toEntity(CierreRuta c) {
        CierreRutaJpaEntity e = new CierreRutaJpaEntity();
        e.setId(c.getId());
        e.setFecha(c.getFecha());
        e.setEfectivo(c.getEfectivo().getValor());
        e.setTransferencias(c.getTransferencias().getValor());
        e.setReguero(c.getReguero().getValor());
        e.setGuardadoEn(c.getGuardadoEn());
        for (FiadoBarrio f : c.getFiados()) {
            CierreRutaJpaEntity.Fiado fiado = new CierreRutaJpaEntity.Fiado();
            fiado.setBarrioId(f.barrioId());
            fiado.setBarrio(f.barrio());
            fiado.setTotal(f.total().getValor());
            e.getFiados().add(fiado);
        }
        return e;
    }

    private CierreRuta toDomain(CierreRutaJpaEntity e) {
        return new CierreRuta(
                e.getId(),
                e.getFecha(),
                e.getFiados().stream()
                        .map(f -> new FiadoBarrio(f.getBarrioId(), f.getBarrio(), Dinero.de(f.getTotal())))
                        .toList(),
                Dinero.de(e.getEfectivo()),
                Dinero.de(e.getTransferencias()),
                Dinero.de(e.getReguero()),
                e.getGuardadoEn());
    }
}
