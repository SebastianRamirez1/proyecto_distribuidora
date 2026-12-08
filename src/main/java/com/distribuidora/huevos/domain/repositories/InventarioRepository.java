package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.Inventario;

public interface InventarioRepository {

    // Retorna la fila única de inventario (creada por schema.sql)
    Inventario findUnico();

    Inventario save(Inventario inventario);

    /**
     * Bloquea la fila del inventario hasta que termine la transacción. Toda operación que mueve huevo
     * (bodega u otras ubicaciones) o la caja del día lo llama primero: así dos ventas a la vez se
     * atienden una detrás de otra y ninguna lee un stock o una caja que la otra ya cambió.
     */
    void bloquear();
}
