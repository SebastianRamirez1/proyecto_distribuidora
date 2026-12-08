package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.distribuidora.huevos.domain.entities.Abono;
import com.distribuidora.huevos.domain.entities.CargaSaldo;
import com.distribuidora.huevos.domain.entities.Cliente;
import com.distribuidora.huevos.domain.entities.Factura;
import com.distribuidora.huevos.domain.enums.TipoCliente;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.repositories.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EliminarClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private FacturaRepository facturaRepository;

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private AbonoRepository abonoRepository;

    @Mock
    private CargaSaldoRepository cargaSaldoRepository;

    @Mock
    private CreditoRepository creditoRepository;

    @InjectMocks
    private EliminarClienteService service;

    private Cliente cliente;

    @BeforeEach
    void setUp() {
        cliente = new Cliente(5L, "Tienda Central", TipoCliente.NORMAL, null, null);
    }

    @Test
    void eliminaClienteExistenteCorrectamente() {
        when(clienteRepository.findById(5L)).thenReturn(Optional.of(cliente));

        assertThatNoException().isThrownBy(() -> service.ejecutar(5L));

        verify(clienteRepository).deleteById(5L);
    }

    @Test
    void sinHistoriaBorraSoloSuCreditoYElCliente() {
        when(clienteRepository.findById(5L)).thenReturn(Optional.of(cliente));

        service.ejecutar(5L);

        InOrder orden = inOrder(creditoRepository, clienteRepository);
        orden.verify(creditoRepository).deleteByClienteId(5L);
        orden.verify(clienteRepository).deleteById(5L);
        verify(ventaRepository, never()).deleteByClienteId(any());
        verify(abonoRepository, never()).deleteByClienteId(any());
        verify(facturaRepository, never()).deleteByClienteId(any());
    }

    @Test
    void conVentasNoSeBorraNada() {
        when(clienteRepository.findById(5L)).thenReturn(Optional.of(cliente));
        when(ventaRepository.existsByClienteId(5L)).thenReturn(true);

        assertThatThrownBy(() -> service.ejecutar(5L))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("Tienda Central");

        verify(creditoRepository, never()).deleteByClienteId(any());
        verify(clienteRepository, never()).deleteById(any());
    }

    @Test
    void conAbonosSaldoAnteriorOFacturasTampocoSeBorra() {
        when(clienteRepository.findById(5L)).thenReturn(Optional.of(cliente));

        when(abonoRepository.findByClienteIdOrderByFechaDesc(5L)).thenReturn(List.of(mock(Abono.class)));
        assertThatThrownBy(() -> service.ejecutar(5L)).isInstanceOf(OperacionNoPermitidaException.class);

        when(abonoRepository.findByClienteIdOrderByFechaDesc(5L)).thenReturn(List.of());
        when(cargaSaldoRepository.findByClienteIdOrderByFechaAsc(5L)).thenReturn(List.of(mock(CargaSaldo.class)));
        assertThatThrownBy(() -> service.ejecutar(5L)).isInstanceOf(OperacionNoPermitidaException.class);

        when(cargaSaldoRepository.findByClienteIdOrderByFechaAsc(5L)).thenReturn(List.of());
        when(facturaRepository.findByClienteIdOrderByFechaDesc(5L)).thenReturn(List.of(mock(Factura.class)));
        assertThatThrownBy(() -> service.ejecutar(5L)).isInstanceOf(OperacionNoPermitidaException.class);

        verify(clienteRepository, never()).deleteById(any());
    }

    @Test
    void clienteNoEncontradoLanzaRecursoNoEncontrado() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ejecutar(99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("99");
    }

    @Test
    void clienteNoEncontradoNoEliminaNada() {
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ejecutar(99L)).isInstanceOf(RecursoNoEncontradoException.class);

        verify(facturaRepository, never()).deleteByClienteId(any());
        verify(ventaRepository, never()).deleteByClienteId(any());
        verify(abonoRepository, never()).deleteByClienteId(any());
        verify(cargaSaldoRepository, never()).deleteByClienteId(any());
        verify(creditoRepository, never()).deleteByClienteId(any());
        verify(clienteRepository, never()).deleteById(any());
    }
}
