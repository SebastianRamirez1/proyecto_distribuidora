package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.Proveedor;
import java.math.BigDecimal;

public record ProveedorResponse(Long id, String nombre, String notas, boolean activo, BigDecimal saldo) {

    public static ProveedorResponse de(Proveedor p) {
        return new ProveedorResponse(
                p.getId(),
                p.getNombre(),
                p.getNotas(),
                p.isActivo(),
                p.getSaldo().getValor());
    }
}
