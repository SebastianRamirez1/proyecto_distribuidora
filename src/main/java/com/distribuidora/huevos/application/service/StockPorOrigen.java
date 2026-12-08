package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.domain.entities.Inventario;
import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import org.springframework.stereotype.Component;

/**
 * Saca o devuelve huevo de la bodega principal (ubicacionId null) o de otra ubicación. Desde otras
 * ubicaciones solo se mueven canastas enteras.
 */
@Component
public class StockPorOrigen {

    private final InventarioRepository inventarioRepository;
    private final UbicacionRepository ubicacionRepository;

    public StockPorOrigen(InventarioRepository inventarioRepository, UbicacionRepository ubicacionRepository) {
        this.inventarioRepository = inventarioRepository;
        this.ubicacionRepository = ubicacionRepository;
    }

    public void sacar(Long ubicacionId, TipoProducto tipo, Cantidad cantidad) {
        inventarioRepository.bloquear();
        if (ubicacionId == null) {
            Inventario bodega = inventarioRepository.findUnico();
            bodega.descontar(tipo, cantidad);
            inventarioRepository.save(bodega);
            return;
        }
        Ubicacion ubicacion = ubicacion(ubicacionId, tipo);
        ubicacion.sacar(tipo, cantidad);
        ubicacionRepository.save(ubicacion);
    }

    public void devolver(Long ubicacionId, TipoProducto tipo, Cantidad cantidad) {
        inventarioRepository.bloquear();
        if (ubicacionId == null) {
            Inventario bodega = inventarioRepository.findUnico();
            bodega.agregar(tipo, cantidad);
            inventarioRepository.save(bodega);
            return;
        }
        Ubicacion ubicacion = ubicacion(ubicacionId, tipo);
        ubicacion.entrar(tipo, cantidad);
        ubicacionRepository.save(ubicacion);
    }

    private Ubicacion ubicacion(Long id, TipoProducto tipo) {
        if (!Ubicacion.TIPOS.contains(tipo)) {
            throw new VentaOperacionException(
                    "Desde otras ubicaciones solo se mueven canastas enteras: las medias salen de la bodega principal");
        }
        return ubicacionRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Ubicación no encontrada con ID: " + id));
    }
}
