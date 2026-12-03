package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.Gasto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record GastoResponse(Long id, LocalDate fecha, String concepto, BigDecimal monto, LocalDateTime registradoEn) {

    public static GastoResponse de(Gasto g) {
        return new GastoResponse(
                g.getId(), g.getFecha(), g.getConcepto(), g.getMonto().getValor(), g.getRegistradoEn());
    }
}
