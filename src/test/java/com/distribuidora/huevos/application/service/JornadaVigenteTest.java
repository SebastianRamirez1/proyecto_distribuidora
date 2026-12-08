package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.distribuidora.huevos.domain.entities.Jornada;
import com.distribuidora.huevos.domain.enums.EstadoJornada;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.JornadaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JornadaVigenteTest {

    private static final LocalDate DIA = LocalDate.of(2026, 11, 1);

    @Mock
    private JornadaRepository jornadaRepository;

    @InjectMocks
    private JornadaVigente jornadaVigente;

    private Jornada jornada(LocalDate fecha, EstadoJornada estado) {
        return new Jornada(1L, fecha, estado, LocalDateTime.now(), null);
    }

    @Test
    void sinJornadaAbiertaCreaLaDeHoyYLaUsa() {
        when(jornadaRepository.findActiva()).thenReturn(Optional.empty());
        when(jornadaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(jornadaVigente.fechaParaRegistrar(null)).isEqualTo(LocalDate.now());
        verify(jornadaRepository).save(any());
    }

    @Test
    void jornadaCerradaNoAdmiteRegistros() {
        when(jornadaRepository.findById(1L)).thenReturn(Optional.of(jornada(DIA, EstadoJornada.CERRADA)));

        assertThatThrownBy(() -> jornadaVigente.fechaParaRegistrar(1L))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void admiteCambiosEnLaJornadaEnCierre() {
        when(jornadaRepository.findActiva()).thenReturn(Optional.of(jornada(DIA, EstadoJornada.ABIERTA)));
        when(jornadaRepository.findEnCierre())
                .thenReturn(Optional.of(jornada(DIA.minusDays(1), EstadoJornada.EN_CIERRE)));

        assertThat(jornadaVigente.admiteCambios(DIA.minusDays(1))).isTrue();
        assertThat(jornadaVigente.admiteCambios(DIA.minusDays(2))).isFalse();
    }

    @Test
    void hoyDespuesDeLiquidarEsLaFechaDeLaJornadaNueva() {
        LocalDate manana = LocalDate.now().plusDays(1);
        when(jornadaRepository.findActiva()).thenReturn(Optional.of(jornada(manana, EstadoJornada.ABIERTA)));

        assertThat(jornadaVigente.hoy()).isEqualTo(manana);
    }

    @Test
    void hoySinJornadaAbiertaEsElCalendarioYNoCreaNinguna() {
        when(jornadaRepository.findActiva()).thenReturn(Optional.empty());

        assertThat(jornadaVigente.hoy()).isEqualTo(LocalDate.now());
        verify(jornadaRepository, never()).save(any());
    }
}
