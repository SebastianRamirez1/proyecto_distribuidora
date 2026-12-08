package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.distribuidora.huevos.domain.entities.*;
import com.distribuidora.huevos.domain.enums.TipoCliente;
import com.distribuidora.huevos.domain.enums.TipoPago;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.RecursoNoEncontradoException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.repositories.*;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import com.distribuidora.huevos.domain.valueobjects.Precio;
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
class AnularVentaServiceTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private InventarioRepository inventarioRepository;

    @Mock
    private CajaRepository cajaRepository;

    @Mock
    private CreditoRepository creditoRepository;

    @Mock
    private UbicacionRepository ubicacionRepository;

    @Mock
    private JornadaVigente jornadaVigente;

    @InjectMocks
    private AnularVentaService service;

    private Cliente cliente;
    private Inventario inventario;

    @BeforeEach
    void setUp() {
        cliente = new Cliente(1L, "Juan", TipoCliente.NORMAL, null, null);
        inventario = new Inventario(1L, 10, 10, 10, 10);
        lenient().when(jornadaVigente.admiteCambios(any())).thenReturn(true);
    }

    // ── venta que salió de otra ubicación ─────────────────────────────────────

    @Test
    void anularVentaDeUbicacionDevuelveElHuevoAEsaUbicacionYNoALaBodega() {
        Venta venta = new Venta(
                1L,
                null,
                TipoProducto.B,
                new Cantidad(4),
                Precio.de("2.50"),
                Precio.cero(),
                TipoPago.EFECTIVO,
                LocalDateTime.now(),
                7L);
        Ubicacion minibodega = new Ubicacion(7L, "Minibodega", true, 0, 0, 0, 1);

        when(ventaRepository.findById(1L)).thenReturn(Optional.of(venta));
        when(ubicacionRepository.findById(7L)).thenReturn(Optional.of(minibodega));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        service.ejecutar(1L);

        assertThat(minibodega.stock(TipoProducto.B)).isEqualTo(5);
        verify(ubicacionRepository).save(minibodega);
        verify(inventarioRepository, never()).findUnico();
    }

    // ── flujo efectivo ────────────────────────────────────────────────────────

    @Test
    void anularVentaEfectivoMarcaComoAnuladaYRestauraStock() {
        Venta venta = ventaEfectivo(1L, TipoProducto.EXTRA, 3, "4.00");

        when(ventaRepository.findById(1L)).thenReturn(Optional.of(venta));
        when(inventarioRepository.findUnico()).thenReturn(inventario);
        Caja caja = Caja.nueva(LocalDate.now());
        caja.registrarPago(TipoPago.EFECTIVO, Dinero.de(venta.calcularTotal().getValor()));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.of(caja));

        service.ejecutar(1L);

        verify(ventaRepository).save(any(Venta.class));
        verify(inventarioRepository).save(any(Inventario.class));
        verify(cajaRepository).save(any(Caja.class));
    }

    @Test
    void anularVentaEfectivoRestauraStockCorrecto() {
        // 3 canastas EXTRA vendidas → al anular deben volver al inventario
        Venta venta = ventaEfectivo(1L, TipoProducto.EXTRA, 3, "4.00");

        when(ventaRepository.findById(1L)).thenReturn(Optional.of(venta));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        ArgumentCaptor<Inventario> invCaptor = ArgumentCaptor.forClass(Inventario.class);
        when(inventarioRepository.findUnico()).thenReturn(inventario);
        when(inventarioRepository.save(invCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(1L);

        // inventario tenía 10 EXTRA; al revertir la venta de 3 debe quedar 13
        assertThat(invCaptor.getValue().getStockExtra()).isEqualTo(13.0);
    }

    @Test
    void anularVentaEfectivoRevierteMovimientoDeCaja() {
        Venta venta = ventaEfectivo(1L, TipoProducto.EXTRA, 2, "4.00"); // total S/8.00

        Caja caja = Caja.nueva(LocalDate.now());
        caja.registrarPago(TipoPago.EFECTIVO, Dinero.de(new java.math.BigDecimal("50.00")));

        when(ventaRepository.findById(1L)).thenReturn(Optional.of(venta));
        when(inventarioRepository.findUnico()).thenReturn(inventario);
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.of(caja));

        ArgumentCaptor<Caja> cajaCaptor = ArgumentCaptor.forClass(Caja.class);
        when(cajaRepository.save(cajaCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(1L);

        // Caja tenía S/50.00; al revertir S/8.00 debe quedar S/42.00
        assertThat(cajaCaptor.getValue().getTotalEfectivo().getValor()).isEqualByComparingTo("42.00");
    }

    // ── flujo fiado ───────────────────────────────────────────────────────────

    @Test
    void anularVentaFiadoRevierteDeudaDelCredito() {
        Venta venta = ventaFiado(2L, TipoProducto.EXTRA, 2, "4.00"); // total S/8.00
        Credito credito = Credito.nuevo(cliente, Dinero.de(new java.math.BigDecimal("8.00")));

        when(ventaRepository.findById(2L)).thenReturn(Optional.of(venta));
        when(inventarioRepository.findUnico()).thenReturn(inventario);
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());
        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));

        ArgumentCaptor<Credito> creditoCaptor = ArgumentCaptor.forClass(Credito.class);
        when(creditoRepository.save(creditoCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(2L);

        // La deuda de S/8.00 fue revertida → montoTotal queda en 0
        assertThat(creditoCaptor.getValue().getMontoTotal().getValor()).isEqualByComparingTo("0.00");
    }

    @Test
    void anularVentaDeJornadaCerradaNoTocaNada() {
        Venta venta = ventaFiado(2L, TipoProducto.EXTRA, 2, "4.00");
        when(ventaRepository.findById(2L)).thenReturn(Optional.of(venta));
        when(jornadaVigente.admiteCambios(any())).thenReturn(false);

        assertThatThrownBy(() -> service.ejecutar(2L))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("jornada cerrada");

        assertThat(venta.isAnulada()).isFalse();
        verify(ventaRepository, never()).save(any());
        verify(inventarioRepository, never()).save(any());
        verify(cajaRepository, never()).save(any());
        verify(creditoRepository, never()).save(any());
    }

    @Test
    void anularFiadoQueElClienteYaAbonoNoSePermite() {
        // Fiado de S/8.00 y el cliente ya abonó S/5.00: solo debe S/3.00
        Venta venta = ventaFiado(2L, TipoProducto.EXTRA, 2, "4.00");
        Credito credito = Credito.nuevo(cliente, Dinero.de(new java.math.BigDecimal("8.00")));
        credito.abonar(Dinero.de(new java.math.BigDecimal("5.00")));
        when(ventaRepository.findById(2L)).thenReturn(Optional.of(venta));
        when(creditoRepository.findByClienteId(1L)).thenReturn(Optional.of(credito));

        assertThatThrownBy(() -> service.ejecutar(2L))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("Juan");

        assertThat(venta.isAnulada()).isFalse();
        verify(creditoRepository, never()).save(any());
        verify(inventarioRepository, never()).save(any());
    }

    @Test
    void anularVentaEfectivoNoTocaCredito() {
        // Una venta en efectivo no debe modificar créditos
        Venta venta = ventaEfectivo(3L, TipoProducto.AA, 1, "3.60");

        when(ventaRepository.findById(3L)).thenReturn(Optional.of(venta));
        when(inventarioRepository.findUnico()).thenReturn(inventario);
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        service.ejecutar(3L);

        verify(creditoRepository, never()).findByClienteId(any());
        verify(creditoRepository, never()).save(any());
    }

    // ── público general (cliente null) ───────────────────────────────────────

    @Test
    void anularVentaPublicoGeneralNoTocaCreditos() {
        // Venta al público general: cliente es null → no existe crédito que revertir
        Venta venta = new Venta(
                5L,
                null,
                TipoProducto.EXTRA,
                new Cantidad(2),
                Precio.de("4.00"),
                Precio.cero(),
                TipoPago.EFECTIVO,
                LocalDateTime.now());

        when(ventaRepository.findById(5L)).thenReturn(Optional.of(venta));
        when(inventarioRepository.findUnico()).thenReturn(inventario);
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        service.ejecutar(5L);

        // Al no haber cliente no debe intentarse acceder al repositorio de créditos
        verify(creditoRepository, never()).findByClienteId(any());
        verify(creditoRepository, never()).save(any());
    }

    @Test
    void anularVentaPublicoGeneralRestauraStockCorrectamente() {
        Venta venta = new Venta(
                6L,
                null,
                TipoProducto.AA,
                new Cantidad(4),
                Precio.de("3.60"),
                Precio.cero(),
                TipoPago.EFECTIVO,
                LocalDateTime.now());

        when(ventaRepository.findById(6L)).thenReturn(Optional.of(venta));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        ArgumentCaptor<Inventario> invCaptor = ArgumentCaptor.forClass(Inventario.class);
        when(inventarioRepository.findUnico()).thenReturn(inventario); // stockAA = 10
        when(inventarioRepository.save(invCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(6L);

        // 10 AA + 4 revertidas = 14
        assertThat(invCaptor.getValue().getStockAA()).isEqualTo(14.0);
    }

    // ── error paths ───────────────────────────────────────────────────────────

    @Test
    void ventaNoEncontradaLanzaExcepcion() {
        when(ventaRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ejecutar(999L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("999");
    }

    @Test
    void anularVentaYaAnuladaLanzaExcepcion() {
        Venta venta = ventaEfectivo(4L, TipoProducto.EXTRA, 1, "4.00");
        venta.anular(); // ya estaba anulada

        when(ventaRepository.findById(4L)).thenReturn(Optional.of(venta));

        assertThatThrownBy(() -> service.ejecutar(4L))
                .isInstanceOf(VentaOperacionException.class)
                .hasMessageContaining("ya fue anulada");
    }

    // ── media canasta ─────────────────────────────────────────────────────────

    @Test
    void anularVentaMediaExtraRestaura0punto5PorUnidad() {
        // Venta de 2 EXTRA_MEDIA → al anular, stock recupera 1.0 (no 2.0)
        Venta venta = new Venta(
                10L,
                cliente,
                TipoProducto.EXTRA_MEDIA,
                new Cantidad(2),
                Precio.de("2.00"),
                Precio.cero(),
                TipoPago.EFECTIVO,
                LocalDateTime.now());

        when(ventaRepository.findById(10L)).thenReturn(Optional.of(venta));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        ArgumentCaptor<Inventario> invCaptor = ArgumentCaptor.forClass(Inventario.class);
        when(inventarioRepository.findUnico()).thenReturn(inventario); // stockExtra = 10
        when(inventarioRepository.save(invCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(10L);

        // 10.0 + (2 × 0.5) = 11.0  — si contara 1 entera por media sería 12.0 (bug)
        assertThat(invCaptor.getValue().getStockExtra()).isEqualTo(11.0);
    }

    @Test
    void anularVentaMediaAARestaura0punto5PorUnidad() {
        // Venta de 1 AA_MEDIA → al anular, stock AA recupera 0.5
        Venta venta = new Venta(
                11L,
                cliente,
                TipoProducto.AA_MEDIA,
                new Cantidad(1),
                Precio.de("1.80"),
                Precio.cero(),
                TipoPago.EFECTIVO,
                LocalDateTime.now());

        when(ventaRepository.findById(11L)).thenReturn(Optional.of(venta));
        when(cajaRepository.findByFecha(any())).thenReturn(Optional.empty());

        ArgumentCaptor<Inventario> invCaptor = ArgumentCaptor.forClass(Inventario.class);
        when(inventarioRepository.findUnico()).thenReturn(inventario); // stockAA = 10
        when(inventarioRepository.save(invCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.ejecutar(11L);

        // 10.0 + 0.5 = 10.5
        assertThat(invCaptor.getValue().getStockAA()).isEqualTo(10.5);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Venta ventaEfectivo(Long id, TipoProducto tipo, int cantidad, String precio) {
        return new Venta(
                id,
                cliente,
                tipo,
                new Cantidad(cantidad),
                Precio.de(precio),
                Precio.cero(),
                TipoPago.EFECTIVO,
                LocalDateTime.now());
    }

    private Venta ventaFiado(Long id, TipoProducto tipo, int cantidad, String precio) {
        return new Venta(
                id,
                cliente,
                tipo,
                new Cantidad(cantidad),
                Precio.de(precio),
                Precio.cero(),
                TipoPago.FIADO,
                LocalDateTime.now());
    }
}
