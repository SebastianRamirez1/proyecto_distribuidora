package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.GuardarMayoristaCommand;
import com.distribuidora.huevos.application.dto.response.MayoristaResponse;
import com.distribuidora.huevos.domain.entities.Mayorista;
import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.MayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Crea o edita un mayorista. Al crearlo puede traer el saldo que tenía en el cuaderno. */
@Service
@Transactional
public class GuardarMayoristaService {

    private final MayoristaRepository mayoristaRepository;
    private final MovimientoMayoristaRepository movimientoRepository;
    private final JornadaVigente jornadaVigente;

    public GuardarMayoristaService(
            MayoristaRepository mayoristaRepository,
            MovimientoMayoristaRepository movimientoRepository,
            JornadaVigente jornadaVigente) {
        this.mayoristaRepository = mayoristaRepository;
        this.movimientoRepository = movimientoRepository;
        this.jornadaVigente = jornadaVigente;
    }

    public MayoristaResponse crear(GuardarMayoristaCommand command) {
        exigirNombreLibre(command.nombre());
        Mayorista mayorista = mayoristaRepository.save(Mayorista.nuevo(command.nombre(), command.notas()));
        BigDecimal saldoInicial = command.saldoInicial();
        if (saldoInicial != null && saldoInicial.compareTo(BigDecimal.ZERO) > 0) {
            MovimientoMayorista mov = MovimientoMayorista.saldoInicial(
                    mayorista.getId(), jornadaVigente.fechaParaRegistrar(null), Dinero.de(saldoInicial));
            mayorista.aplicar(mov);
            movimientoRepository.save(mov);
            mayorista = mayoristaRepository.save(mayorista);
        }
        return MayoristaResponse.de(mayorista);
    }

    public MayoristaResponse actualizar(Long id, GuardarMayoristaCommand command) {
        Mayorista mayorista = buscar(id);
        if (!mayorista.getNombre().equalsIgnoreCase(command.nombre().trim())) {
            exigirNombreLibre(command.nombre());
        }
        mayorista.actualizar(command.nombre(), command.notas());
        return MayoristaResponse.de(mayoristaRepository.save(mayorista));
    }

    public MayoristaResponse cambiarEstado(Long id, boolean activo) {
        Mayorista mayorista = buscar(id);
        if (activo) {
            mayorista.activar();
        } else {
            mayorista.desactivar();
        }
        return MayoristaResponse.de(mayoristaRepository.save(mayorista));
    }

    private Mayorista buscar(Long id) {
        return mayoristaRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mayorista no encontrado con ID: " + id));
    }

    private void exigirNombreLibre(String nombre) {
        if (mayoristaRepository.existsByNombre(nombre.trim())) {
            throw new OperacionNoPermitidaException("Ya existe un mayorista llamado " + nombre.trim());
        }
    }
}
