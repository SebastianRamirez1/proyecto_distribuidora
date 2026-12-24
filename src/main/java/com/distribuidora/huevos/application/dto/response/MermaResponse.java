package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.Merma;
import com.distribuidora.huevos.domain.enums.MotivoMerma;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MermaResponse(
        Long id,
        LocalDate fecha,
        MotivoMerma motivo,
        TipoProducto tipoProducto,
        int cantidad,
        Long ubicacionId,
        String nota,
        LocalDateTime registradaEn) {

    public static MermaResponse de(Merma m) {
        return new MermaResponse(
                m.id(),
                m.fecha(),
                m.motivo(),
                m.tipoProducto(),
                m.cantidad(),
                m.ubicacionId(),
                m.nota(),
                m.registradaEn());
    }
}
