package com.distribuidora.huevos.application.service;

import com.distribuidora.huevos.application.dto.command.RegistrarAbonoCommand;
import com.distribuidora.huevos.domain.entities.Abono;
import com.distribuidora.huevos.domain.entities.Caja;
import com.distribuidora.huevos.domain.entities.Credito;
import com.distribuidora.huevos.domain.enums.EstadoJornada;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.AbonoRepository;
import com.distribuidora.huevos.domain.repositories.CajaRepository;
import com.distribuidora.huevos.domain.repositories.CreditoRepository;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.JornadaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RegistrarAbonoService {

    private final CreditoRepository creditoRepository;
    private final CajaRepository cajaRepository;
    private final AbonoRepository abonoRepository;
    private final JornadaRepository jornadaRepository;
    private final InventarioRepository inventarioRepository;

    public RegistrarAbonoService(
            CreditoRepository creditoRepository,
            CajaRepository cajaRepository,
            AbonoRepository abonoRepository,
            JornadaRepository jornadaRepository,
            InventarioRepository inventarioRepository) {
        this.creditoRepository = creditoRepository;
        this.cajaRepository = cajaRepository;
        this.abonoRepository = abonoRepository;
        this.jornadaRepository = jornadaRepository;
        this.inventarioRepository = inventarioRepository;
    }

    public void ejecutar(RegistrarAbonoCommand command) {
        // Mismo bloqueo que las ventas: dos abonos a la vez no pueden pasar del saldo ni pisar la caja
        inventarioRepository.bloquear();
        Abono abono = Abono.nuevo(command.getClienteId(), Dinero.de(command.getMonto()), command.getMedioPago());
        Credito credito = creditoRepository
                .findByClienteId(command.getClienteId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe crédito para el cliente con ID: " + command.getClienteId()));

        Dinero monto = Dinero.de(command.getMonto());
        credito.abonar(monto);
        creditoRepository.save(credito);

        // Igual que ventas: si viene jornadaId usar esa fecha, si no usar la ABIERTA.
        LocalDate fechaJornada;
        if (command.getJornadaId() != null) {
            var jornada = jornadaRepository
                    .findById(command.getJornadaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Jornada no encontrada con ID: " + command.getJornadaId()));
            if (jornada.getEstado() == EstadoJornada.CERRADA) {
                throw new OperacionNoPermitidaException("La jornada ya está cerrada: no admite registros nuevos");
            }
            fechaJornada = jornada.getFecha();
        } else {
            fechaJornada = jornadaRepository
                    .findActiva()
                    .map(com.distribuidora.huevos.domain.entities.Jornada::getFecha)
                    .orElse(LocalDate.now());
        }
        Caja caja = cajaRepository.findByFecha(fechaJornada).orElse(Caja.nueva(fechaJornada));
        caja.registrarAbono(command.getMedioPago(), monto);
        cajaRepository.save(caja);

        // Registra el abono individual para poder consultarlo en el historial.
        abonoRepository.save(abono);
    }
}
