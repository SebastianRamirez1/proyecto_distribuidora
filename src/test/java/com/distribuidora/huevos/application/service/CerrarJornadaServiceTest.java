package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.distribuidora.huevos.application.dto.response.HojaLiquidacionResponse;
import com.distribuidora.huevos.application.dto.response.JornadaResponse;
import com.distribuidora.huevos.domain.entities.Jornada;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.EstadoJornada;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.JornadaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CerrarJornadaServiceTest {

    @Mock
    private JornadaRepository jornadaRepository;

    @Mock
    private HojaLiquidacionService hojaLiquidacion;

    @InjectMocks
    private CerrarJornadaService service;

    /** Hoja del día como la devolvería el servicio: guardada o no, al día o no. */
    private void hoja(boolean guardada, boolean desactualizada, List<ConceptoHoja> revisar) {
        HojaLiquidacionResponse hoja = mock(HojaLiquidacionResponse.class);
        lenient().when(hoja.guardada()).thenReturn(guardada);
        lenient().when(hoja.desactualizada()).thenReturn(desactualizada);
        lenient().when(hoja.revisar()).thenReturn(revisar);
        lenient().when(hojaLiquidacion.consultar(HOY)).thenReturn(hoja);
    }

    private Jornada enCierre() {
        Jornada enCierre = new Jornada(
                1L, HOY, EstadoJornada.EN_CIERRE, LocalDateTime.now().minusDays(1), null);
        when(jornadaRepository.findEnCierre()).thenReturn(Optional.of(enCierre));
        return enCierre;
    }

    @Test
    void sinHojaGuardadaNoCierra() {
        enCierre();
        hoja(false, false, List.of());

        assertThatThrownBy(() -> service.ejecutar())
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("guarda la hoja");
        verify(jornadaRepository, never()).save(any());
    }

    @Test
    void conBancoOInventarioViejosNoCierraYDiceQueVolverAGuardar() {
        enCierre();
        hoja(true, false, List.of(ConceptoHoja.INVENTARIO, ConceptoHoja.BANCO));

        assertThatThrownBy(() -> service.ejecutar())
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("inventario")
                .hasMessageContaining("banco")
                .hasMessageContaining("hoja");
        verify(jornadaRepository, never()).save(any());
    }

    @Test
    void conHojaDesactualizadaNoCierra() {
        enCierre();
        hoja(true, true, List.of());

        assertThatThrownBy(() -> service.ejecutar())
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("vuelve a guardar");
        verify(jornadaRepository, never()).save(any());
    }

    private static final LocalDate HOY = LocalDate.of(2026, 1, 14);

    @Test
    void cerrarPasaJornadaEnCierreACerrada() {
        Jornada enCierre = new Jornada(
                1L, HOY, EstadoJornada.EN_CIERRE, LocalDateTime.now().minusDays(1), null);

        when(jornadaRepository.findEnCierre()).thenReturn(Optional.of(enCierre));
        hoja(true, false, List.of());

        ArgumentCaptor<Jornada> captor = ArgumentCaptor.forClass(Jornada.class);
        when(jornadaRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar();

        Jornada guardada = captor.getValue();
        assertThat(guardada.getEstado()).isEqualTo(EstadoJornada.CERRADA);
        assertThat(guardada.getCerradaEn()).isNotNull();
    }

    @Test
    void cerrarRetornaResponseConEstadoCerrada() {
        Jornada enCierre = new Jornada(
                1L, HOY, EstadoJornada.EN_CIERRE, LocalDateTime.now().minusDays(1), null);

        when(jornadaRepository.findEnCierre()).thenReturn(Optional.of(enCierre));
        hoja(true, false, List.of());
        when(jornadaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        JornadaResponse result = service.ejecutar();

        assertThat(result.estado()).isEqualTo(EstadoJornada.CERRADA);
        assertThat(result.fecha()).isEqualTo(HOY);
    }

    @Test
    void cerrarFallaSiNoHayJornadaEnCierre() {
        when(jornadaRepository.findEnCierre()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ejecutar())
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("cierre");
    }
}
