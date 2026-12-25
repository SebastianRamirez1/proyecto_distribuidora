package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.RegistrarMermaCommand;
import com.distribuidora.huevos.application.dto.response.MermaResponse;
import com.distribuidora.huevos.domain.entities.Merma;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.MermaRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Huevo dañado (roto, podrido, cambiado a un cliente) o repuesto por el proveedor: mueve el
 * inventario de la bodega o de otra ubicación y queda anotado en la jornada. Se registra y se anula
 * solo con la jornada abierta o en cierre.
 *
 * <p>Sin fecha se usa la jornada abierta, igual que al cargar huevo.
 */
@Service
@Transactional
public class MermaService {

    private final MermaRepository mermaRepository;
    private final InventarioRepository inventarioRepository;
    private final StockPorOrigen stock;
    private final JornadaVigente jornadaVigente;

    public MermaService(
            MermaRepository mermaRepository,
            InventarioRepository inventarioRepository,
            StockPorOrigen stock,
            JornadaVigente jornadaVigente) {
        this.mermaRepository = mermaRepository;
        this.inventarioRepository = inventarioRepository;
        this.stock = stock;
        this.jornadaVigente = jornadaVigente;
    }

    @Transactional(readOnly = true)
    public List<MermaResponse> consultar(LocalDate fecha) {
        return mermaRepository.findByFecha(fecha == null ? jornadaVigente.hoy() : fecha).stream()
                .map(MermaResponse::de)
                .toList();
    }

    public MermaResponse registrar(LocalDate fecha, RegistrarMermaCommand command) {
        inventarioRepository.bloquear();
        LocalDate dia = fecha == null ? jornadaVigente.fechaParaRegistrar(null) : fecha;
        exigirEditable(dia);
        Merma merma = Merma.nueva(
                dia,
                command.tipoProducto(),
                new Cantidad(command.cantidad()),
                command.motivo(),
                command.ubicacionId(),
                command.nota());
        mover(merma, merma.motivo().isEntra());
        return MermaResponse.de(mermaRepository.save(merma));
    }

    /** Anula lo anotado y deshace su efecto en el inventario. */
    public void anular(Long id) {
        inventarioRepository.bloquear();
        Merma merma = mermaRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Huevo dañado no encontrado con ID: " + id));
        exigirEditable(merma.fecha());
        mover(merma, !merma.motivo().isEntra());
        mermaRepository.deleteById(id);
    }

    private void mover(Merma merma, boolean entra) {
        Cantidad cantidad = new Cantidad(merma.cantidad());
        if (entra) {
            stock.devolver(merma.ubicacionId(), merma.tipoProducto(), cantidad);
        } else {
            stock.sacar(merma.ubicacionId(), merma.tipoProducto(), cantidad);
        }
    }

    private void exigirEditable(LocalDate fecha) {
        if (!jornadaVigente.admiteCambios(fecha)) {
            throw new OperacionNoPermitidaException("La jornada de esa fecha ya está cerrada: no se puede cambiar");
        }
    }
}
