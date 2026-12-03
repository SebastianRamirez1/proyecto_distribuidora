package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.MovimientoProveedorCommand;
import com.distribuidora.huevos.application.dto.response.MovimientoProveedorResponse;
import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.entities.Proveedor;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
import com.distribuidora.huevos.domain.repositories.ProveedorRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra deudas nuevas (cargos) y pagos a un proveedor en la jornada. */
@Service
@Transactional
public class RegistrarMovimientoProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final MovimientoProveedorRepository movimientoRepository;
    private final JornadaVigente jornadaVigente;

    public RegistrarMovimientoProveedorService(
            ProveedorRepository proveedorRepository,
            MovimientoProveedorRepository movimientoRepository,
            JornadaVigente jornadaVigente) {
        this.proveedorRepository = proveedorRepository;
        this.movimientoRepository = movimientoRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public MovimientoProveedorResponse cargo(Long proveedorId, MovimientoProveedorCommand command) {
        Proveedor proveedor = buscar(proveedorId);
        LocalDate fecha = jornadaVigente.fechaParaRegistrar(command.jornadaId());
        return guardar(
                proveedor,
                MovimientoProveedor.cargo(proveedorId, fecha, Dinero.de(command.monto()), command.descripcion()));
    }

    public MovimientoProveedorResponse pago(Long proveedorId, MovimientoProveedorCommand command) {
        Proveedor proveedor = buscar(proveedorId);
        LocalDate fecha = jornadaVigente.fechaParaRegistrar(command.jornadaId());
        return guardar(
                proveedor,
                MovimientoProveedor.pago(
                        proveedorId, fecha, Dinero.de(command.monto()), command.desdeBanco(), command.descripcion()));
    }

    private MovimientoProveedorResponse guardar(Proveedor proveedor, MovimientoProveedor mov) {
        proveedor.aplicar(mov);
        proveedorRepository.save(proveedor);
        return MovimientoProveedorResponse.de(movimientoRepository.save(mov));
    }

    private Proveedor buscar(Long id) {
        return proveedorRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor no encontrado con ID: " + id));
    }
}
