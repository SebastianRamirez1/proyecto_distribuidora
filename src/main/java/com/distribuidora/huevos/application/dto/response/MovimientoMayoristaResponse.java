package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMayorista;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MovimientoMayoristaResponse(
        Long id,
        Long mayoristaId,
        LocalDate fecha,
        TipoMovimientoMayorista tipo,
        TipoProducto tipoProducto,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal monto,
        TipoPago medioPago,
        String descripcion,
        Long ubicacionId,
        LocalDateTime registradoEn) {

    public static MovimientoMayoristaResponse de(MovimientoMayorista m) {
        return new MovimientoMayoristaResponse(
                m.getId(),
                m.getMayoristaId(),
                m.getFecha(),
                m.getTipo(),
                m.getTipoProducto(),
                m.getCantidad(),
                m.getPrecioUnitario() == null ? null : m.getPrecioUnitario().getValor(),
                m.getMonto().getValor(),
                m.getMedioPago(),
                m.getDescripcion(),
                m.getUbicacionId(),
                m.getRegistradoEn());
    }
}
