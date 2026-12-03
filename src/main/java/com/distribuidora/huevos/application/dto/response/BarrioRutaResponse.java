package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.BarrioRuta;

public record BarrioRutaResponse(Long id, String nombre, boolean activo) {

    public static BarrioRutaResponse de(BarrioRuta b) {
        return new BarrioRutaResponse(b.getId(), b.getNombre(), b.isActivo());
    }
}
