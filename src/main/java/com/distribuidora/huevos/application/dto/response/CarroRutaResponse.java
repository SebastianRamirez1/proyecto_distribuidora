package com.distribuidora.huevos.application.dto.response;

import com.distribuidora.huevos.domain.entities.CarroDelDia;
import com.distribuidora.huevos.domain.entities.MovimientoCarro;
import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.enums.TipoMovimientoCarro;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Carro de la ruta en una jornada: movimientos y, por tipo, cargado, devuelto y vendido. */
public record CarroRutaResponse(
        LocalDate fecha, boolean editable, List<Movimiento> movimientos, List<Resumen> resumen) {

    public record Movimiento(
            Long id,
            TipoMovimientoCarro tipo,
            Long ubicacionId,
            TipoProducto tipoProducto,
            int cantidad,
            LocalDateTime registradoEn) {}

    public record Resumen(TipoProducto tipoProducto, int cargado, int devuelto, int vendido) {}

    public static CarroRutaResponse de(LocalDate fecha, boolean editable, CarroDelDia carro) {
        List<Movimiento> movimientos = carro.getMovimientos().stream()
                .map(CarroRutaResponse::movimiento)
                .toList();
        List<Resumen> resumen = Ubicacion.TIPOS.stream()
                .sorted()
                .map(t -> new Resumen(t, carro.cargado(t), carro.devuelto(t), carro.vendido(t)))
                .toList();
        return new CarroRutaResponse(fecha, editable, movimientos, resumen);
    }

    private static Movimiento movimiento(MovimientoCarro m) {
        return new Movimiento(
                m.getId(), m.getTipo(), m.getUbicacionId(), m.getTipoProducto(), m.getCantidad(), m.getRegistradoEn());
    }
}
