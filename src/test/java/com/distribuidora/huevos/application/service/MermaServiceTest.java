package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.distribuidora.huevos.application.dto.command.RegistrarMermaCommand;
import com.distribuidora.huevos.domain.entities.Merma;
import com.distribuidora.huevos.domain.enums.MotivoMerma;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.MermaRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MermaServiceTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 20);

    @Mock
    private MermaRepository mermaRepository;

    @Mock
    private InventarioRepository inventarioRepository;

    @Mock
    private StockPorOrigen stock;

    @Mock
    private JornadaVigente jornadaVigente;

    @InjectMocks
    private MermaService service;

    private static Merma rota() {
        return Merma.nueva(DIA, TipoProducto.EXTRA, new Cantidad(2), MotivoMerma.ROTO, null, null);
    }

    @Test
    void enUnaJornadaCerradaNoSeMueveElInventario() {
        when(jornadaVigente.admiteCambios(DIA)).thenReturn(false);
        when(mermaRepository.findById(5L)).thenReturn(Optional.of(rota()));

        assertThatThrownBy(() -> service.registrar(
                        DIA, new RegistrarMermaCommand(MotivoMerma.ROTO, TipoProducto.EXTRA, 2, null, null)))
                .isInstanceOf(OperacionNoPermitidaException.class);
        assertThatThrownBy(() -> service.anular(5L)).isInstanceOf(OperacionNoPermitidaException.class);

        verifyNoInteractions(stock);
        verify(mermaRepository, never()).save(any());
        verify(mermaRepository, never()).deleteById(any());
    }

    @Test
    void alAnularBloqueaAntesDeLeerParaNoDevolverElHuevoDosVeces() {
        when(jornadaVigente.admiteCambios(DIA)).thenReturn(true);
        when(mermaRepository.findById(5L)).thenReturn(Optional.of(rota()));

        service.anular(5L);

        InOrder orden = inOrder(inventarioRepository, mermaRepository, stock);
        orden.verify(inventarioRepository).bloquear();
        orden.verify(mermaRepository).findById(5L);
        orden.verify(stock).devolver(null, TipoProducto.EXTRA, new Cantidad(2));
        orden.verify(mermaRepository).deleteById(5L);
    }
}
