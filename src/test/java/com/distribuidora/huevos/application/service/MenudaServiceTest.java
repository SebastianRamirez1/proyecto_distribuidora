package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.distribuidora.huevos.application.dto.command.RegistrarMovimientoMenudaCommand;
import com.distribuidora.huevos.domain.entities.MovimientoMenuda;
import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMenuda;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.repositories.MovimientoMenudaRepository;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MenudaServiceTest {

    private static final LocalDate CERRADA = LocalDate.of(2026, 12, 20);
    private static final BigDecimal MONTO = BigDecimal.valueOf(50_000);

    @Mock
    private MovimientoMenudaRepository repository;

    @Mock
    private JornadaVigente jornadaVigente;

    @InjectMocks
    private MenudaService service;

    @Test
    void enUnaJornadaCerradaNoSeAnotaNiSeBorraNada() {
        when(jornadaVigente.admiteCambios(CERRADA)).thenReturn(false);
        when(repository.findById(7L))
                .thenReturn(Optional.of(MovimientoMenuda.nuevo(
                        CERRADA, TipoMovimientoMenuda.ENTRA, ConceptoHoja.REGUERO, Dinero.de(MONTO), null)));

        assertThatThrownBy(() -> service.registrar(
                        CERRADA,
                        new RegistrarMovimientoMenudaCommand(
                                TipoMovimientoMenuda.ENTRA, ConceptoHoja.REGUERO, MONTO, null)))
                .isInstanceOf(OperacionNoPermitidaException.class);
        assertThatThrownBy(() -> service.eliminar(7L)).isInstanceOf(OperacionNoPermitidaException.class);

        verify(repository, never()).save(any());
        verify(repository, never()).deleteById(any());
    }
}
