package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.CierreRuta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Bloque de la ruta en la hoja. {@code guardado}: ya se guardó para esa fecha (si no, es una
 * propuesta con los fiados del último cierre). {@code editable}: la jornada sigue abierta o en
 * cierre.
 */
public record CierreRutaResponse(
        LocalDate fecha,
        boolean guardado,
        boolean editable,
        LocalDateTime guardadoEn,
        List<Fiado> fiados,
        BigDecimal totalFiados,
        BigDecimal efectivo,
        BigDecimal transferencias,
        BigDecimal reguero) {

    public record Fiado(Long barrioId, String barrio, BigDecimal total) {}

    public static CierreRutaResponse de(CierreRuta c, boolean guardado, boolean editable) {
        return new CierreRutaResponse(
                c.getFecha(),
                guardado,
                editable,
                guardado ? c.getGuardadoEn() : null,
                c.getFiados().stream()
                        .map(f -> new Fiado(f.barrioId(), f.barrio(), f.total().getValor()))
                        .toList(),
                c.totalFiados().getValor(),
                c.getEfectivo().getValor(),
                c.getTransferencias().getValor(),
                c.getReguero().getValor());
    }
}
