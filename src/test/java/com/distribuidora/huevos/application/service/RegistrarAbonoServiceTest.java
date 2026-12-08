package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.distribuidora.huevos.application.dto.command.RegistrarAbonoCommand;
import com.distribuidora.huevos.domain.entities.Abono;
import com.distribuidora.huevos.domain.entities.Caja;
import com.distribuidora.huevos.domain.entities.Cliente;
import com.distribuidora.huevos.domain.entities.Credito;
import com.distribuidora.huevos.domain.entities.Jornada;
import com.distribuidora.huevos.domain.enums.EstadoJornada;
import com.distribuidora.huevos.domain.enums.TipoCliente;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.repositories.AbonoRepository;
import com.distribuidora.huevos.domain.repositories.CajaRepository;
import com.distribuidora.huevos.domain.repositories.CreditoRepository;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.JornadaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegistrarAbonoServiceTest {

    @Mock
    private CreditoRepository creditoRepository;

    @Mock
    private CajaRepository cajaRepository;

    @Mock
    private AbonoRepository abonoRepository;

    @Mock
    private JornadaRepository jornadaRepository;

    @Mock
    private InventarioRepository inventarioRepository;

    @InjectMocks
    private RegistrarAbonoService service;

    private Cliente cliente;
    private Credito credito;

    private static final LocalDate FECHA_JORNADA = LocalDate.of(2026, 1, 15);

    @BeforeEach
    void setUp() {
        cliente = new Cliente(1L, "Juan", TipoCliente.NORMAL, null, null);
        credito = Credito.nuevo(cliente, Dinero.de(new BigDecimal("100000.00")));

        // Jornada activa por defecto para todos los tests que no pasan jornadaId
        Jornada jornadaActiva = new Jornada(
                1L,
                FECHA_JORNADA,
                com.distribuidora.huevos.domain.enums.EstadoJornada.ABIERTA,
                LocalDateTime.now(),
                null);
        lenient().when(jornadaRepository.findActiva()).thenReturn(Optional.of(jornadaActiva));
    }

    // ── flujo normal ──────────────────────────────────────────────────────────

    @Test
    void abonoPagadoConFiadoSeRechazaSinTocarNada() {
        assertThatThrownBy(() -> service.ejecutar(crearCommand(1L, "10000.00", TipoPago.FIADO)))
                .isInstanceOf(VentaOperacionException.class)
                .hasMessageContaining("efectivo o por transferencia");
        verify(creditoRepository, never()).save(any());
        verify(cajaRepository, never()).save(any());
        verify(abonoRepository, never()).save(any());
    }

    @Test
    void abonoAUnaJornadaCerradaSeRechaza() {
        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));
        when(jornadaRepository.findById(7L))
                .thenReturn(Optional.of(new Jornada(
                        7L,
                        LocalDate.of(2026, 1, 9),
                        EstadoJornada.CERRADA,
                        LocalDateTime.now().minusDays(2),
                        LocalDateTime.now().minusDays(1))));
        RegistrarAbonoCommand command = crearCommand(1L, "10000.00", TipoPago.EFECTIVO);
        command.setJornadaId(7L);

        assertThatThrownBy(() -> service.ejecutar(command)).isInstanceOf(OperacionNoPermitidaException.class);
        verify(cajaRepository, never()).save(any());
        verify(abonoRepository, never()).save(any());
    }

    @Test
    void abonoActualizaCreditoYPersiste() {
        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());
        when(cajaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(abonoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(crearCommand(1L, "40000.00", TipoPago.EFECTIVO));

        verify(creditoRepository).save(any(Credito.class));
        verify(cajaRepository).save(any(Caja.class));
        verify(abonoRepository).save(any(Abono.class));
    }

    // ── contabilidad de caja: regla de negocio crítica ────────────────────────

    @Test
    void abonoEfectivoRefleja_EnEfectivo_YAbonos_SinDobleConteo() {
        // Escenario: abono de S/20,000 en efectivo.
        // Debe sumarse a totalEfectivo (dinero físico) Y a totalAbonos (informativo).
        // calcularTotalCobrado() = efectivo + transferencia → no hay doble conteo.
        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        ArgumentCaptor<Caja> cajaCaptor = ArgumentCaptor.forClass(Caja.class);
        when(cajaRepository.save(cajaCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));
        when(abonoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(crearCommand(1L, "20000.00", TipoPago.EFECTIVO));

        Caja cajaGuardada = cajaCaptor.getValue();
        assertThat(cajaGuardada.getTotalEfectivo().getValor())
                .as("El abono en efectivo debe reflejarse en el cajón de efectivo")
                .isEqualByComparingTo("20000.00");
        assertThat(cajaGuardada.getTotalAbonos().getValor())
                .as("Debe quedar registro de la deuda cobrada hoy")
                .isEqualByComparingTo("20000.00");
        assertThat(cajaGuardada.calcularTotalCobrado().getValor())
                .as("totalCobrado no debe contar los abonos dos veces")
                .isEqualByComparingTo("20000.00");
    }

    @Test
    void abonoTransferenciaRefleja_EnTransferencia_YAbonos() {
        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        ArgumentCaptor<Caja> cajaCaptor = ArgumentCaptor.forClass(Caja.class);
        when(cajaRepository.save(cajaCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));
        when(abonoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(crearCommand(1L, "15000.00", TipoPago.TRANSFERENCIA));

        Caja cajaGuardada = cajaCaptor.getValue();
        assertThat(cajaGuardada.getTotalTransferencia().getValor()).isEqualByComparingTo("15000.00");
        assertThat(cajaGuardada.getTotalAbonos().getValor()).isEqualByComparingTo("15000.00");
        assertThat(cajaGuardada.getTotalEfectivo().getValor()).isEqualByComparingTo("0.00");
    }

    @Test
    void abonoReutilizaCajaExistenteSiHayUnaDiaria() {
        // Hay una caja con S/50,000 en efectivo de ventas del día.
        // El abono de S/20,000 debe sumarle, no crear una caja nueva.
        Caja cajaExistente = Caja.nueva(LocalDate.now());
        cajaExistente.registrarPago(TipoPago.EFECTIVO, Dinero.de(new BigDecimal("50000.00")));

        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.of(cajaExistente));

        ArgumentCaptor<Caja> cajaCaptor = ArgumentCaptor.forClass(Caja.class);
        when(cajaRepository.save(cajaCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));
        when(abonoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(crearCommand(1L, "20000.00", TipoPago.EFECTIVO));

        Caja cajaGuardada = cajaCaptor.getValue();
        // 50k de ventas + 20k del abono = 70k en efectivo
        assertThat(cajaGuardada.getTotalEfectivo().getValor()).isEqualByComparingTo("70000.00");
        assertThat(cajaGuardada.getTotalAbonos().getValor()).isEqualByComparingTo("20000.00");
    }

    // ── error paths ───────────────────────────────────────────────────────────

    @Test
    void clienteSinCreditoLanzaExcepcion() {
        when(creditoRepository.findByClienteId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ejecutar(crearCommand(99L, "100.00", TipoPago.EFECTIVO)))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("99");
    }

    @Test
    void abonoMayorAlSaldoLanzaExcepcionDelDominio() {
        // El crédito tiene 100k pero se intenta abonar 999k.
        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));

        assertThatThrownBy(() -> service.ejecutar(crearCommand(1L, "999999.00", TipoPago.EFECTIVO)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("excede el saldo pendiente");
    }

    // ── jornada específica (hoja anterior) ───────────────────────────────────

    @Test
    void abonoConJornadaIdUsaFechaDeEsaJornada() {
        LocalDate fechaAnterior = LocalDate.of(2026, 1, 10);
        Jornada jornadaAnterior = new Jornada(
                99L,
                fechaAnterior,
                com.distribuidora.huevos.domain.enums.EstadoJornada.EN_CIERRE,
                LocalDateTime.now().minusDays(1),
                null);

        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));
        when(jornadaRepository.findById(99L)).thenReturn(Optional.of(jornadaAnterior));
        when(cajaRepository.findByFecha(fechaAnterior)).thenReturn(Optional.empty());
        when(cajaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(abonoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RegistrarAbonoCommand command = crearCommand(1L, "10000.00", TipoPago.EFECTIVO);
        command.setJornadaId(99L);

        service.ejecutar(command);

        // Debe consultar la caja de la fecha anterior, no la activa
        verify(cajaRepository).findByFecha(fechaAnterior);
        verify(jornadaRepository, never()).findActiva();
    }

    @Test
    void abonoConJornadaIdInvalidoLanzaExcepcion() {
        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));
        when(jornadaRepository.findById(999L)).thenReturn(Optional.empty());

        RegistrarAbonoCommand command = crearCommand(1L, "5000.00", TipoPago.EFECTIVO);
        command.setJornadaId(999L);

        assertThatThrownBy(() -> service.ejecutar(command))
                .isInstanceOf(com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException.class)
                .hasMessageContaining("999");
    }

    // ── helper ────────────────────────────────────────────────────────────────

    private RegistrarAbonoCommand crearCommand(Long clienteId, String monto, TipoPago medioPago) {
        RegistrarAbonoCommand command = new RegistrarAbonoCommand();
        command.setClienteId(clienteId);
        command.setMonto(new BigDecimal(monto));
        command.setMedioPago(medioPago);
        return command;
    }
}
