package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.MovimientoUbicacion;
import com.distribuidora.huevos.domain.enums.TipoMovimientoUbicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MovimientoUbicacionResponse(
        Long id,
        Long ubicacionId,
        LocalDate fecha,
        TipoMovimientoUbicacion tipo,
        TipoProducto tipoProducto,
        int cantidad,
        boolean conBodega,
        String descripcion,
        LocalDateTime registradoEn) {

    public static MovimientoUbicacionResponse de(MovimientoUbicacion m) {
        return new MovimientoUbicacionResponse(
                m.getId(),
                m.getUbicacionId(),
                m.getFecha(),
                m.getTipo(),
                m.getTipoProducto(),
                m.getCantidad(),
                m.isConBodega(),
                m.getDescripcion(),
                m.getRegistradoEn());
    }
}
