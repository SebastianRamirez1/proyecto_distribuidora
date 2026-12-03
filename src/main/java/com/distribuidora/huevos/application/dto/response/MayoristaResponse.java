package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.Mayorista;
import java.math.BigDecimal;

public record MayoristaResponse(Long id, String nombre, String notas, boolean activo, BigDecimal saldo) {

    public static MayoristaResponse de(Mayorista m) {
        return new MayoristaResponse(
                m.getId(),
                m.getNombre(),
                m.getNotas(),
                m.isActivo(),
                m.getSaldo().getValor());
    }
}
