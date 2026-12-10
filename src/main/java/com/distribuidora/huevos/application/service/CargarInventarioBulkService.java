package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.CargarInventarioBulkCommand;
import com.distribuidora.huevos.application.dto.response.InventarioResponse;
import com.distribuidora.huevos.domain.entities.EntradaInventario;
import com.distribuidora.huevos.domain.entities.Inventario;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.repositories.EntradaInventarioRepository;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga todos los tipos de huevo en una sola transacción.
 * Reemplaza las 4 llamadas separadas a CargarInventarioService.
 */
@Service
@Transactional
public class CargarInventarioBulkService {

    private final InventarioRepository inventarioRepository;
    private final EntradaInventarioRepository entradaRepository;
    private final JornadaVigente jornadaVigente;

    public CargarInventarioBulkService(
            InventarioRepository inventarioRepository,
            EntradaInventarioRepository entradaRepository,
            JornadaVigente jornadaVigente) {
        this.inventarioRepository = inventarioRepository;
        this.entradaRepository = entradaRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public InventarioResponse ejecutar(CargarInventarioBulkCommand command) {
        inventarioRepository.bloquear();
        Inventario inventario = inventarioRepository.findUnico();

        Map<TipoProducto, Integer> cargas = new EnumMap<>(TipoProducto.class);
        cargas.put(TipoProducto.EXTRA, command.getExtra());
        cargas.put(TipoProducto.AA, command.getAa());
        cargas.put(TipoProducto.A, command.getA());
        cargas.put(TipoProducto.B, command.getB());
        cargas.values().removeIf(c -> c <= 0);
        cargas.forEach((tipo, cantidad) -> inventario.agregar(tipo, new Cantidad(cantidad)));

        inventarioRepository.save(inventario);
        if (!cargas.isEmpty()) {
            LocalDate fecha = jornadaVigente.fechaParaRegistrar(null);
            cargas.forEach((tipo, cantidad) -> entradaRepository.save(EntradaInventario.nueva(fecha, tipo, cantidad)));
        }

        return new InventarioResponse(
                inventario.getStockExtra(), inventario.getStockAA(), inventario.getStockA(), inventario.getStockB());
    }
}
