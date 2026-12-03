package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.distribuidora.huevos.application.dto.command.RegistrarGastoCommand;
import com.distribuidora.huevos.application.dto.response.GastoResponse;
import com.distribuidora.huevos.domain.entities.Gasto;
import com.distribuidora.huevos.domain.entities.Jornada;
import com.distribuidora.huevos.domain.enums.EstadoJornada;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.GastoRepository;
import com.distribuidora.huevos.domain.repositories.JornadaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GastoServicesTest {

    private static final LocalDate JORNADA = LocalDate.of(2026, 11, 1);

    @Mock
    private GastoRepository gastoRepository;

    @Mock
    private JornadaRepository jornadaRepository;

    private Jornada jornada(Long id, LocalDate fecha, EstadoJornada estado) {
        return new Jornada(id, fecha, estado, LocalDateTime.now(), null);
    }

    private RegistrarGastoCommand cmd(Long jornadaId) {
        RegistrarGastoCommand c = new RegistrarGastoCommand();
        c.setConcepto("Bolsas");
        c.setMonto(new BigDecimal("15000"));
        c.setJornadaId(jornadaId);
        return c;
    }

    @Test
    void registraConLaFechaDeLaJornadaActivaNoLaDelCalendario() {
        when(jornadaRepository.findActiva()).thenReturn(Optional.of(jornada(1L, JORNADA, EstadoJornada.ABIERTA)));
        when(gastoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        GastoResponse r =
                new RegistrarGastoService(gastoRepository, new JornadaVigente(jornadaRepository)).ejecutar(cmd(null));

        assertThat(r.fecha()).isEqualTo(JORNADA);
        assertThat(r.monto()).isEqualByComparingTo("15000");
    }

    @Test
    void registraEnLaJornadaEnCierreSiSeIndica() {
        LocalDate ayer = JORNADA.minusDays(1);
        when(jornadaRepository.findById(7L)).thenReturn(Optional.of(jornada(7L, ayer, EstadoJornada.EN_CIERRE)));
        when(gastoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        GastoResponse r =
                new RegistrarGastoService(gastoRepository, new JornadaVigente(jornadaRepository)).ejecutar(cmd(7L));

        assertThat(r.fecha()).isEqualTo(ayer);
    }

    @Test
    void noRegistraEnJornadaCerrada() {
        when(jornadaRepository.findById(7L)).thenReturn(Optional.of(jornada(7L, JORNADA, EstadoJornada.CERRADA)));

        RegistrarGastoService service =
                new RegistrarGastoService(gastoRepository, new JornadaVigente(jornadaRepository));

        assertThatThrownBy(() -> service.ejecutar(cmd(7L))).isInstanceOf(OperacionNoPermitidaException.class);
        verify(gastoRepository, never()).save(any());
    }

    @Test
    void eliminaGastoDeLaJornadaActiva() {
        Gasto g = new Gasto(3L, JORNADA, "Comida", Dinero.de(BigDecimal.TEN), LocalDateTime.now());
        when(gastoRepository.findById(3L)).thenReturn(Optional.of(g));
        when(jornadaRepository.findActiva()).thenReturn(Optional.of(jornada(1L, JORNADA, EstadoJornada.ABIERTA)));

        new EliminarGastoService(gastoRepository, new JornadaVigente(jornadaRepository)).ejecutar(3L);

        verify(gastoRepository).deleteById(3L);
    }

    @Test
    void noEliminaGastoDeJornadaCerrada() {
        Gasto viejo = new Gasto(3L, JORNADA.minusDays(5), "Comida", Dinero.de(BigDecimal.TEN), LocalDateTime.now());
        when(gastoRepository.findById(3L)).thenReturn(Optional.of(viejo));
        when(jornadaRepository.findActiva()).thenReturn(Optional.of(jornada(1L, JORNADA, EstadoJornada.ABIERTA)));
        when(jornadaRepository.findEnCierre()).thenReturn(Optional.empty());

        EliminarGastoService service = new EliminarGastoService(gastoRepository, new JornadaVigente(jornadaRepository));

        assertThatThrownBy(() -> service.ejecutar(3L)).isInstanceOf(OperacionNoPermitidaException.class);
        verify(gastoRepository, never()).deleteById(any());
    }

    @Test
    void eliminarGastoInexistenteDa404() {
        when(gastoRepository.findById(99L)).thenReturn(Optional.empty());

        EliminarGastoService service = new EliminarGastoService(gastoRepository, new JornadaVigente(jornadaRepository));

        assertThatThrownBy(() -> service.ejecutar(99L)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
