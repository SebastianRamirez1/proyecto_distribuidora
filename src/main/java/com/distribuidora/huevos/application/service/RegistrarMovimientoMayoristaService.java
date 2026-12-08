package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.AbonoMayoristaCommand;
import com.distribuidora.huevos.application.dto.command.VentaMayoristaCommand;
import com.distribuidora.huevos.application.dto.response.MovimientoMayoristaResponse;
import com.distribuidora.huevos.domain.entities.Mayorista;
import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra ventas especiales y abonos de un mayorista.
 *
 * <p>La venta sale de las canastas de la bodega principal o de otra ubicación (descuenta ese
 * inventario) pero no entra en la caja ni en las ventas normales: queda en la cuenta del mayorista.
 */
@Service
@Transactional
public class RegistrarMovimientoMayoristaService {

    private final MayoristaRepository mayoristaRepository;
    private final MovimientoMayoristaRepository movimientoRepository;
    private final StockPorOrigen stock;
    private final JornadaVigente jornadaVigente;

    public RegistrarMovimientoMayoristaService(
            MayoristaRepository mayoristaRepository,
            MovimientoMayoristaRepository movimientoRepository,
            StockPorOrigen stock,
            JornadaVigente jornadaVigente) {
        this.mayoristaRepository = mayoristaRepository;
        this.movimientoRepository = movimientoRepository;
        this.stock = stock;
        this.jornadaVigente = jornadaVigente;
    }

    public MovimientoMayoristaResponse venta(Long mayoristaId, VentaMayoristaCommand command) {
        Mayorista mayorista = buscar(mayoristaId);
        LocalDate fecha = jornadaVigente.fechaParaRegistrar(command.jornadaId());
        Cantidad cantidad = new Cantidad(command.cantidad());
        MovimientoMayorista mov = MovimientoMayorista.venta(
                mayoristaId,
                fecha,
                command.tipoProducto(),
                cantidad,
                Dinero.de(command.precioUnitario()),
                command.ubicacionId());
        mayorista.aplicar(mov);

        stock.sacar(command.ubicacionId(), command.tipoProducto(), cantidad);

        mayoristaRepository.save(mayorista);
        return MovimientoMayoristaResponse.de(movimientoRepository.save(mov));
    }

    public MovimientoMayoristaResponse abono(Long mayoristaId, AbonoMayoristaCommand command) {
        Mayorista mayorista = buscar(mayoristaId);
        LocalDate fecha = jornadaVigente.fechaParaRegistrar(command.jornadaId());
        MovimientoMayorista mov = MovimientoMayorista.abono(
                mayoristaId, fecha, Dinero.de(command.monto()), command.medioPago(), command.descripcion());
        mayorista.aplicar(mov);
        mayoristaRepository.save(mayorista);
        return MovimientoMayoristaResponse.de(movimientoRepository.save(mov));
    }

    private Mayorista buscar(Long id) {
        return mayoristaRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mayorista no encontrado con ID: " + id));
    }
}
