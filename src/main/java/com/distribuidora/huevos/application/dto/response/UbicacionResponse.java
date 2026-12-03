package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.Ubicacion;

public record UbicacionResponse(
        Long id, String nombre, boolean activa, int stockExtra, int stockAA, int stockA, int stockB, int total) {

    public static UbicacionResponse de(Ubicacion u) {
        return new UbicacionResponse(
                u.getId(),
                u.getNombre(),
                u.isActiva(),
                u.getStockExtra(),
                u.getStockAA(),
                u.getStockA(),
                u.getStockB(),
                u.total());
    }
}
