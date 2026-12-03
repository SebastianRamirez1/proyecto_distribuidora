package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarProveedorCommand;
import com.distribuidora.huevos.application.dto.response.ProveedorResponse;
import com.distribuidora.huevos.domain.entities.MovimientoProveedor;
import com.distribuidora.huevos.domain.entities.Proveedor;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MovimientoProveedorRepository;
import com.distribuidora.huevos.domain.repositories.ProveedorRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Crea o edita un proveedor. Al crearlo puede traer la deuda que tenía en el cuaderno. */
@Service
@Transactional
public class GuardarProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final MovimientoProveedorRepository movimientoRepository;
    private final JornadaVigente jornadaVigente;

    public GuardarProveedorService(
            ProveedorRepository proveedorRepository,
            MovimientoProveedorRepository movimientoRepository,
            JornadaVigente jornadaVigente) {
        this.proveedorRepository = proveedorRepository;
        this.movimientoRepository = movimientoRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public ProveedorResponse crear(GuardarProveedorCommand command) {
        exigirNombreLibre(command.nombre());
        Proveedor proveedor = proveedorRepository.save(Proveedor.nuevo(command.nombre(), command.notas()));
        BigDecimal saldoInicial = command.saldoInicial();
        if (saldoInicial != null && saldoInicial.compareTo(BigDecimal.ZERO) > 0) {
            MovimientoProveedor mov = MovimientoProveedor.saldoInicial(
                    proveedor.getId(), jornadaVigente.fechaParaRegistrar(null), Dinero.de(saldoInicial));
            proveedor.aplicar(mov);
            movimientoRepository.save(mov);
            proveedor = proveedorRepository.save(proveedor);
        }
        return ProveedorResponse.de(proveedor);
    }

    public ProveedorResponse actualizar(Long id, GuardarProveedorCommand command) {
        Proveedor proveedor = buscar(id);
        if (!proveedor.getNombre().equalsIgnoreCase(command.nombre().trim())) {
            exigirNombreLibre(command.nombre());
        }
        proveedor.actualizar(command.nombre(), command.notas());
        return ProveedorResponse.de(proveedorRepository.save(proveedor));
    }

    public ProveedorResponse cambiarEstado(Long id, boolean activo) {
        Proveedor proveedor = buscar(id);
        if (activo) {
            proveedor.activar();
        } else {
            proveedor.desactivar();
        }
        return ProveedorResponse.de(proveedorRepository.save(proveedor));
    }

    private Proveedor buscar(Long id) {
        return proveedorRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Proveedor no encontrado con ID: " + id));
    }

    private void exigirNombreLibre(String nombre) {
        if (proveedorRepository.existsByNombre(nombre.trim())) {
            throw new OperacionNoPermitidaException("Ya existe un proveedor llamado " + nombre.trim());
        }
    }
}
