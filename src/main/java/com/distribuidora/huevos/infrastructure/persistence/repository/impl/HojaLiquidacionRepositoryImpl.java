package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.HojaLiquidacion;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.repositories.HojaLiquidacionRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.infrastructure.persistence.entity.HojaLiquidacionJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.HojaLiquidacionJpaRepository;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class HojaLiquidacionRepositoryImpl implements HojaLiquidacionRepository {

    private final HojaLiquidacionJpaRepository jpaRepository;

    public HojaLiquidacionRepositoryImpl(HojaLiquidacionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public HojaLiquidacion save(HojaLiquidacion hoja) {
        HojaLiquidacionJpaEntity e = new HojaLiquidacionJpaEntity();
        e.setId(hoja.getId());
        e.setFecha(hoja.getFecha());
        e.setGuardadaEn(hoja.getGuardadaEn());
        hoja.getMontos().forEach((c, m) -> e.getMontos().put(c, m.getValor()));
        return toDomain(jpaRepository.save(e));
    }

    @Override
    public Optional<HojaLiquidacion> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFecha(fecha).map(this::toDomain);
    }

    @Override
    public Optional<HojaLiquidacion> findUltimaAntesDe(LocalDate fecha) {
        return jpaRepository.findFirstByFechaBeforeOrderByFechaDesc(fecha).map(this::toDomain);
    }

    @Override
    public List<LocalDate> findFechas() {
        return jpaRepository.findFechas();
    }

    private HojaLiquidacion toDomain(HojaLiquidacionJpaEntity e) {
        Map<ConceptoHoja, Dinero> montos = new EnumMap<>(ConceptoHoja.class);
        e.getMontos().forEach((c, m) -> montos.put(c, Dinero.de(m)));
        return new HojaLiquidacion(e.getId(), e.getFecha(), montos, e.getGuardadaEn());
    }
}
