package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.LiquidacionInventario;
import com.distribuidora.huevos.domain.repositories.LiquidacionInventarioRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.ExcepcionPrecio;
import com.distribuidora.huevos.domain.valueobjects.LineaLiquidacion;
import com.distribuidora.huevos.infrastructure.persistence.entity.LiquidacionInventarioJpaEntity;
import com.distribuidora.huevos.infrastructure.persistence.repository.LiquidacionInventarioJpaRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class LiquidacionInventarioRepositoryImpl implements LiquidacionInventarioRepository {

    private final LiquidacionInventarioJpaRepository jpaRepository;

    public LiquidacionInventarioRepositoryImpl(LiquidacionInventarioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public LiquidacionInventario save(LiquidacionInventario liq) {
        return toDomain(jpaRepository.save(toEntity(liq)));
    }

    @Override
    public Optional<LiquidacionInventario> findByFecha(LocalDate fecha) {
        return jpaRepository.findByFecha(fecha).map(this::toDomain);
    }

    @Override
    public Optional<LiquidacionInventario> findUltimaAntesDe(LocalDate fecha) {
        return jpaRepository.findFirstByFechaBeforeOrderByFechaDesc(fecha).map(this::toDomain);
    }

    private LiquidacionInventarioJpaEntity toEntity(LiquidacionInventario liq) {
        LiquidacionInventarioJpaEntity e = new LiquidacionInventarioJpaEntity();
        e.setId(liq.getId());
        e.setFecha(liq.getFecha());
        e.setGuardadaEn(liq.getGuardadaEn());
        for (LineaLiquidacion l : liq.getLineas()) {
            LiquidacionInventarioJpaEntity.Linea linea = new LiquidacionInventarioJpaEntity.Linea();
            linea.setTipoProducto(l.tipo());
            linea.setSistema(l.sistema());
            linea.setContado(l.contado());
            linea.setUbicaciones(l.ubicaciones());
            linea.setPrecioBase(l.precioBase().getValor());
            e.getLineas().add(linea);
        }
        for (ExcepcionPrecio x : liq.getExcepciones()) {
            LiquidacionInventarioJpaEntity.Excepcion exc = new LiquidacionInventarioJpaEntity.Excepcion();
            exc.setTipoProducto(x.tipo());
            exc.setCantidad(x.cantidad());
            exc.setPrecio(x.precio().getValor());
            e.getExcepciones().add(exc);
        }
        return e;
    }

    private LiquidacionInventario toDomain(LiquidacionInventarioJpaEntity e) {
        return new LiquidacionInventario(
                e.getId(),
                e.getFecha(),
                e.getLineas().stream()
                        .map(l -> new LineaLiquidacion(
                                l.getTipoProducto(),
                                l.getSistema(),
                                l.getContado(),
                                l.getUbicaciones(),
                                Dinero.de(l.getPrecioBase())))
                        .toList(),
                e.getExcepciones().stream()
                        .map(x -> new ExcepcionPrecio(x.getTipoProducto(), x.getCantidad(), Dinero.de(x.getPrecio())))
                        .toList(),
                e.getGuardadaEn());
    }
}
