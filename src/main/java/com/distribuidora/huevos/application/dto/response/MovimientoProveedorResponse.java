package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.enums.TipoMovimientoProveedor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MovimientoProveedorResponse(
        Long id,
        Long proveedorId,
        LocalDate fecha,
        TipoMovimientoProveedor tipo,
        BigDecimal monto,
        boolean desdeBanco,
        String descripcion,
        LocalDateTime registradoEn) {

    public static MovimientoProveedorResponse de(MovimientoProveedor m) {
        return new MovimientoProveedorResponse(
                m.getId(),
                m.getProveedorId(),
                m.getFecha(),
                m.getTipo(),
                m.getMonto().getValor(),
                m.isDesdeBanco(),
                m.getDescripcion(),
                m.getRegistradoEn());
    }
}
