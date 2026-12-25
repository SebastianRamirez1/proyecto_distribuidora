package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.MovimientoMenuda;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMenuda;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MovimientoMenudaResponse(
        Long id,
        LocalDate fecha,
        TipoMovimientoMenuda tipo,
        ConceptoHoja lugar,
        BigDecimal monto,
        String nota,
        LocalDateTime registradoEn) {

    public static MovimientoMenudaResponse de(MovimientoMenuda m) {
        return new MovimientoMenudaResponse(
                m.id(), m.fecha(), m.tipo(), m.lugar(), m.monto().getValor(), m.nota(), m.registradoEn());
    }
}
