package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.Retiro;
import com.distribuidora.huevos.domain.enums.OrigenRetiro;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record RetiroResponse(
        Long id, LocalDate fecha, OrigenRetiro origen, String concepto, BigDecimal monto, LocalDateTime registradoEn) {

    public static RetiroResponse de(Retiro r) {
        return new RetiroResponse(
                r.getId(),
                r.getFecha(),
                r.getOrigen(),
                r.getConcepto(),
                r.getMonto().getValor(),
                r.getRegistradoEn());
    }
}
