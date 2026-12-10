package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.CargarInventarioCommand;
import com.distribuidora.huevos.application.dto.response.InventarioResponse;
import com.distribuidora.huevos.domain.entities.EntradaInventario;
import com.distribuidora.huevos.domain.entities.Inventario;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.EntradaInventarioRepository;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CargarInventarioService {

    private final InventarioRepository inventarioRepository;
    private final EntradaInventarioRepository entradaRepository;
    private final JornadaVigente jornadaVigente;

    public CargarInventarioService(
            InventarioRepository inventarioRepository,
            EntradaInventarioRepository entradaRepository,
            JornadaVigente jornadaVigente) {
        this.inventarioRepository = inventarioRepository;
        this.entradaRepository = entradaRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public InventarioResponse ejecutar(CargarInventarioCommand command) {
        inventarioRepository.bloquear();
        if (command.getTipoProducto() == TipoProducto.EXTRA_MEDIA
                || command.getTipoProducto() == TipoProducto.AA_MEDIA) {
            throw new OperacionNoPermitidaException(
                    "Las medias canastas no se cargan al inventario. Carga canastas EXTRA o AA completas.");
        }
        Inventario inventario = inventarioRepository.findUnico();
        inventario.agregar(command.getTipoProducto(), new Cantidad(command.getCantidad()));
        inventarioRepository.save(inventario);
        entradaRepository.save(EntradaInventario.nueva(
                jornadaVigente.fechaParaRegistrar(null), command.getTipoProducto(), command.getCantidad()));
        return new InventarioResponse(
                inventario.getStockExtra(), inventario.getStockAA(), inventario.getStockA(), inventario.getStockB());
    }
}
