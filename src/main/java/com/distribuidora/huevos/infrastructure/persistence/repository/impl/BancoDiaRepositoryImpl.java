package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.BancoDia;
import com.distribuidora.huevos.domain.enums.ConceptoBanco;
import com.distribuidora.huevos.domain.repositories.BancoDiaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.BancoDiaJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.BancoDiaJpaRepository;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class BancoDiaRepositoryImpl implements BancoDiaRepository {

    private final BancoDiaJpaRepository jpaRepository;

    public BancoDiaRepositoryImpl(BancoDiaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public BancoDia save(BancoDia banco) {
        BancoDiaJpaEntity e = new BancoDiaJpaEntity();
        e.setId(banco.getId());
        e.setFecha(banco.getFecha());
        e.setSaldoAnterior(banco.getSaldoAnterior().getValor());
        e.setGuardadoEn(banco.getGuardadoEn());
        banco.getMontos().forEach((c, m) -> e.getMontos().put(c, m.getValor()));
        return toDomain(jpaRepository.save(e));
    }

    @Override
    public Optional<BancoDia> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFecha(fecha).map(this::toDomain);
    }

    @Override
    public Optional<BancoDia> findUltimoAntesDe(LocalDate fecha) {
        return jpaRepository.findFirstByFechaBeforeOrderByFechaDesc(fecha).map(this::toDomain);
    }

    private BancoDia toDomain(BancoDiaJpaEntity e) {
        Map<ConceptoBanco, Dinero> montos = new EnumMap<>(ConceptoBanco.class);
        e.getMontos().forEach((c, m) -> montos.put(c, Dinero.de(m)));
        return new BancoDia(e.getId(), e.getFecha(), Dinero.de(e.getSaldoAnterior()), montos, e.getGuardadoEn());
    }
}
