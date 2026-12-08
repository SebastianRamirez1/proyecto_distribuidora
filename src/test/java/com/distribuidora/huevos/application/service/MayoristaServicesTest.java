package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.distribuidora.huevos.application.dto.command.GuardarMayoristaCommand;
import com.distribuidora.huevos.application.dto.command.VentaMayoristaCommand;
import com.distribuidora.huevos.domain.entities.Inventario;
import com.distribuidora.huevos.domain.entities.Mayorista;
import com.distribuidora.huevos.domain.entities.MovimientoMayorista;
import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.StockInsuficienteException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.MayoristaRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoMayoristaRepository;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import com.distribuidora.huevos.domain.valueobjects.Cantidad;
import com.distribuidora.huevos.domain.valueobjects.Dinero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MayoristaServicesTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 1);

    @Mock
    private MayoristaRepository mayoristaRepository;

    @Mock
    private MovimientoMayoristaRepository movimientoRepository;

    @Mock
    private InventarioRepository inventarioRepository;

    @Mock
    private UbicacionRepository ubicacionRepository;

    @Mock
    private JornadaVigente jornadaVigente;

    private Mayorista mayorista;
    private Inventario inventario;

    private StockPorOrigen stock() {
        return new StockPorOrigen(inventarioRepository, ubicacionRepository);
    }

    @BeforeEach
    void setUp() {
        mayorista = new Mayorista(1L, "Mayorista Uno", null, true, Dinero.cero(), LocalDateTime.now());
        inventario = new Inventario(1L, 50, 200, 10, 10);
    }

    @Test
    void ventaDescuentaInventarioYSubeSaldo() {
        when(mayoristaRepository.findById(1L)).thenReturn(Optional.of(mayorista));
        when(jornadaVigente.fechaParaRegistrar(null)).thenReturn(HOY);
        when(inventarioRepository.findUnico()).thenReturn(inventario);
        when(movimientoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var r = new RegistrarMovimientoMayoristaService(
                        mayoristaRepository, movimientoRepository, stock(), jornadaVigente)
                .venta(1L, new VentaMayoristaCommand(TipoProducto.AA, 100, new BigDecimal("15800"), null, null));

        assertThat(r.monto()).isEqualByComparingTo("1580000");
        assertThat(r.fecha()).isEqualTo(HOY);
        assertThat(inventario.getStockAA()).isEqualTo(100);
        assertThat(mayorista.getSaldo().getValor()).isEqualByComparingTo("1580000");
        verify(inventarioRepository).save(inventario);
    }

    @Test
    void ventaSinStockNoGuardaNada() {
        when(mayoristaRepository.findById(1L)).thenReturn(Optional.of(mayorista));
        when(jornadaVigente.fechaParaRegistrar(null)).thenReturn(HOY);
        when(inventarioRepository.findUnico()).thenReturn(inventario);

        var service = new RegistrarMovimientoMayoristaService(
                mayoristaRepository, movimientoRepository, stock(), jornadaVigente);

        assertThatThrownBy(() ->
                        service.venta(1L, new VentaMayoristaCommand(TipoProducto.A, 11, BigDecimal.TEN, null, null)))
                .isInstanceOf(StockInsuficienteException.class);
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void ventaDesdeOtraUbicacionDescuentaDeAhiYNoDeLaBodega() {
        Ubicacion hugo = new Ubicacion(5L, "Bodega Hugo", true, 0, 600, 0, 0);
        when(mayoristaRepository.findById(1L)).thenReturn(Optional.of(mayorista));
        when(jornadaVigente.fechaParaRegistrar(null)).thenReturn(HOY);
        when(ubicacionRepository.findById(5L)).thenReturn(Optional.of(hugo));
        when(movimientoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var r = new RegistrarMovimientoMayoristaService(
                        mayoristaRepository, movimientoRepository, stock(), jornadaVigente)
                .venta(1L, new VentaMayoristaCommand(TipoProducto.AA, 550, new BigDecimal("15800"), null, 5L));

        assertThat(r.ubicacionId()).isEqualTo(5L);
        assertThat(hugo.getStockAA()).isEqualTo(50);
        assertThat(inventario.getStockAA()).isEqualTo(200);
        verify(ubicacionRepository).save(hugo);
        verify(inventarioRepository, never()).save(any());
    }

    @Test
    void ventaDesdeUbicacionSoloDeCanastasEnteras() {
        when(mayoristaRepository.findById(1L)).thenReturn(Optional.of(mayorista));
        when(jornadaVigente.fechaParaRegistrar(null)).thenReturn(HOY);

        var service = new RegistrarMovimientoMayoristaService(
                mayoristaRepository, movimientoRepository, stock(), jornadaVigente);

        assertThatThrownBy(() -> service.venta(
                        1L, new VentaMayoristaCommand(TipoProducto.AA_MEDIA, 2, BigDecimal.TEN, null, 5L)))
                .isInstanceOf(VentaOperacionException.class);
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void anularVentaDesdeUbicacionDevuelveLasCanastasAEsaUbicacion() {
        Ubicacion hugo = new Ubicacion(5L, "Bodega Hugo", true, 0, 30, 0, 0);
        MovimientoMayorista venta =
                MovimientoMayorista.venta(1L, HOY, TipoProducto.AA, new Cantidad(20), Dinero.de(BigDecimal.TEN), 5L);
        mayorista.aplicar(venta);
        when(movimientoRepository.findById(9L)).thenReturn(Optional.of(venta));
        when(jornadaVigente.admiteCambios(HOY)).thenReturn(true);
        when(mayoristaRepository.findById(1L)).thenReturn(Optional.of(mayorista));
        when(ubicacionRepository.findById(5L)).thenReturn(Optional.of(hugo));

        new AnularMovimientoMayoristaService(mayoristaRepository, movimientoRepository, stock(), jornadaVigente)
                .ejecutar(9L);

        assertThat(hugo.getStockAA()).isEqualTo(50);
        assertThat(inventario.getStockAA()).isEqualTo(200);
        verify(inventarioRepository, never()).save(any());
    }

    @Test
    void anularVentaDevuelveCanastasYRevierteSaldo() {
        MovimientoMayorista venta =
                MovimientoMayorista.venta(1L, HOY, TipoProducto.AA, new Cantidad(20), Dinero.de(BigDecimal.TEN));
        mayorista.aplicar(venta);
        MovimientoMayorista guardada = new MovimientoMayorista(
                9L,
                1L,
                HOY,
                venta.getTipo(),
                venta.getTipoProducto(),
                20,
                venta.getPrecioUnitario(),
                venta.getMonto(),
                null,
                null,
                LocalDateTime.now());
        when(movimientoRepository.findById(9L)).thenReturn(Optional.of(guardada));
        when(jornadaVigente.admiteCambios(HOY)).thenReturn(true);
        when(mayoristaRepository.findById(1L)).thenReturn(Optional.of(mayorista));
        when(inventarioRepository.findUnico()).thenReturn(inventario);

        new AnularMovimientoMayoristaService(mayoristaRepository, movimientoRepository, stock(), jornadaVigente)
                .ejecutar(9L);

        assertThat(inventario.getStockAA()).isEqualTo(220);
        assertThat(mayorista.getSaldo().getValor()).isEqualByComparingTo("0");
        verify(movimientoRepository).deleteById(9L);
    }

    @Test
    void noAnulaMovimientoDeJornadaCerrada() {
        MovimientoMayorista viejo = new MovimientoMayorista(
                9L,
                1L,
                HOY.minusDays(3),
                MovimientoMayorista.saldoInicial(1L, HOY, Dinero.de(BigDecimal.TEN))
                        .getTipo(),
                null,
                null,
                null,
                Dinero.de(BigDecimal.TEN),
                null,
                null,
                LocalDateTime.now());
        when(movimientoRepository.findById(9L)).thenReturn(Optional.of(viejo));
        when(jornadaVigente.admiteCambios(HOY.minusDays(3))).thenReturn(false);

        var service = new AnularMovimientoMayoristaService(
                mayoristaRepository, movimientoRepository, stock(), jornadaVigente);

        assertThatThrownBy(() -> service.ejecutar(9L)).isInstanceOf(OperacionNoPermitidaException.class);
        verify(movimientoRepository, never()).deleteById(any());
    }

    @Test
    void crearConSaldoInicialRegistraElMovimiento() {
        when(mayoristaRepository.existsByNombre("Mayorista Dos")).thenReturn(false);
        when(mayoristaRepository.save(any())).thenAnswer(inv -> {
            Mayorista m = inv.getArgument(0);
            return new Mayorista(2L, m.getNombre(), m.getNotas(), m.isActivo(), m.getSaldo(), m.getCreadoEn());
        });
        when(jornadaVigente.fechaParaRegistrar(null)).thenReturn(HOY);

        var r = new GuardarMayoristaService(mayoristaRepository, movimientoRepository, jornadaVigente)
                .crear(new GuardarMayoristaCommand("Mayorista Dos", null, new BigDecimal("4505000")));

        assertThat(r.saldo()).isEqualByComparingTo("4505000");
        verify(movimientoRepository).save(any());
    }

    @Test
    void noPermiteNombresRepetidos() {
        when(mayoristaRepository.existsByNombre("Mayorista Uno")).thenReturn(true);

        var service = new GuardarMayoristaService(mayoristaRepository, movimientoRepository, jornadaVigente);

        assertThatThrownBy(() -> service.crear(new GuardarMayoristaCommand(" Mayorista Uno ", null, null)))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }
}
