package com.distribuidora.huevos.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.distribuidora.huevos.application.dto.command.MovimientoCarroCommand;
import com.distribuidora.huevos.application.dto.response.CarroRutaResponse;
import com.distribuidora.huevos.domain.entities.Inventario;
import com.distribuidora.huevos.domain.entities.MovimientoCarro;
import com.distribuidora.huevos.domain.entities.Ubicacion;
import com.distribuidora.huevos.domain.enums.TipoMovimientoCarro;
import com.distribuidora.huevos.domain.enums.TipoProducto;
import com.distribuidora.huevos.domain.exceptions.OperacionNoPermitidaException;
import com.distribuidora.huevos.domain.exceptions.StockInsuficienteException;
import com.distribuidora.huevos.domain.exceptions.VentaOperacionException;
import com.distribuidora.huevos.domain.repositories.InventarioRepository;
import com.distribuidora.huevos.domain.repositories.MovimientoCarroRepository;
import com.distribuidora.huevos.domain.repositories.UbicacionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CarroRutaServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 7);

    @Mock
    private MovimientoCarroRepository movimientoRepository;

    @Mock
    private InventarioRepository inventarioRepository;

    @Mock
    private UbicacionRepository ubicacionRepository;

    @Mock
    private JornadaVigente jornadaVigente;

    @InjectMocks
    private CarroRutaService service;

    private Inventario bodega;
    private Ubicacion minibodega;

    @BeforeEach
    void setUp() {
        bodega = new Inventario(1L, 0, 50, 0, 0);
        minibodega = new Ubicacion(7L, "Minibodega", true, 0, 20, 0, 0);
        when(jornadaVigente.admiteCambios(HOY)).thenReturn(true);
        when(inventarioRepository.findUnico()).thenReturn(bodega);
        when(ubicacionRepository.findById(7L)).thenReturn(Optional.of(minibodega));
        when(movimientoRepository.findByFecha(HOY)).thenReturn(List.of());
    }

    private static MovimientoCarro guardado(long id, TipoMovimientoCarro tipo, Long ubicacionId, int cantidad) {
        return new MovimientoCarro(id, HOY, tipo, ubicacionId, TipoProducto.AA, cantidad, false, LocalDateTime.now());
    }

    @Test
    void cargarDesdeLaBodegaPrincipalDescuentaSuInventario() {
        service.registrar(HOY, new MovimientoCarroCommand(TipoMovimientoCarro.CARGA, TipoProducto.AA, 30, null, false));

        assertThat(bodega.getStockAA()).isEqualTo(20.0);
        verify(movimientoRepository).save(any(MovimientoCarro.class));
        verify(ubicacionRepository, never()).save(any());
    }

    @Test
    void cargarDesdeUnaUbicacionDescuentaDeEllaYNoDeLaBodega() {
        service.registrar(HOY, new MovimientoCarroCommand(TipoMovimientoCarro.CARGA, TipoProducto.AA, 15, 7L, false));

        assertThat(minibodega.getStockAA()).isEqualTo(5);
        assertThat(bodega.getStockAA()).isEqualTo(50.0);
        verify(ubicacionRepository).save(minibodega);
    }

    @Test
    void cargarMasDeLoQueHayEnLaUbicacionSeRechaza() {
        assertThatThrownBy(() -> service.registrar(
                        HOY, new MovimientoCarroCommand(TipoMovimientoCarro.CARGA, TipoProducto.AA, 21, 7L, false)))
                .isInstanceOf(StockInsuficienteException.class);
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void elSobranteVuelveALaUbicacionElegidaYQuedaComoNoVendido() {
        when(movimientoRepository.findByFecha(HOY))
                .thenReturn(List.of(guardado(1L, TipoMovimientoCarro.CARGA, null, 30)))
                .thenReturn(List.of(
                        guardado(1L, TipoMovimientoCarro.CARGA, null, 30),
                        guardado(2L, TipoMovimientoCarro.DEVOLUCION, 7L, 4)));

        CarroRutaResponse r = service.registrar(
                HOY, new MovimientoCarroCommand(TipoMovimientoCarro.DEVOLUCION, TipoProducto.AA, 4, 7L, false));

        assertThat(minibodega.getStockAA()).isEqualTo(24);
        assertThat(bodega.getStockAA()).isEqualTo(50.0);
        CarroRutaResponse.Resumen aa = r.resumen().stream()
                .filter(x -> x.tipoProducto() == TipoProducto.AA)
                .findFirst()
                .orElseThrow();
        assertThat(aa.cargado()).isEqualTo(30);
        assertThat(aa.devuelto()).isEqualTo(4);
        assertThat(aa.vendido()).isEqualTo(26);
    }

    @Test
    void devolverSinHaberCargadoSeRechaza() {
        assertThatThrownBy(() -> service.registrar(
                        HOY,
                        new MovimientoCarroCommand(TipoMovimientoCarro.DEVOLUCION, TipoProducto.AA, 1, null, false)))
                .isInstanceOf(VentaOperacionException.class);
        assertThat(bodega.getStockAA()).isEqualTo(50.0);
    }

    @Test
    void cargarParaMananaSaleHoyDeLaBodega() {
        CarroRutaResponse r = service.registrar(
                HOY, new MovimientoCarroCommand(TipoMovimientoCarro.CARGA, TipoProducto.AA, 30, null, true));

        assertThat(bodega.getStockAA()).isEqualTo(20.0);
        verify(movimientoRepository).save(any(MovimientoCarro.class));
        assertThat(r).isNotNull();
    }

    @Test
    void elSobranteQueSeQuedaEnElCarroNoTocaNingunaBodega() {
        when(movimientoRepository.findByFecha(HOY))
                .thenReturn(List.of(guardado(1L, TipoMovimientoCarro.CARGA, null, 30)));

        service.registrar(
                HOY, new MovimientoCarroCommand(TipoMovimientoCarro.DEVOLUCION, TipoProducto.AA, 4, null, true));

        assertThat(bodega.getStockAA()).isEqualTo(50.0);
        verify(inventarioRepository, never()).save(any());
        verify(ubicacionRepository, never()).save(any());
        verify(movimientoRepository).save(any(MovimientoCarro.class));
    }

    @Test
    void noSeAnulaLoQueQuedoParaMananaSiYaSalioEnLaRuta() {
        MovimientoCarro paraManana = new MovimientoCarro(
                5L, HOY, TipoMovimientoCarro.CARGA, null, TipoProducto.AA, 30, true, LocalDateTime.now());
        when(movimientoRepository.findById(5L)).thenReturn(Optional.of(paraManana));
        when(movimientoRepository.existeDespuesDe(HOY)).thenReturn(true);

        assertThatThrownBy(() -> service.anular(5L)).isInstanceOf(OperacionNoPermitidaException.class);
        verify(movimientoRepository, never()).deleteById(any());
    }

    @Test
    void conLaJornadaCerradaNoSeTocaElCarro() {
        LocalDate vieja = LocalDate.of(2026, 1, 1);
        when(jornadaVigente.admiteCambios(vieja)).thenReturn(false);
        assertThatThrownBy(() -> service.registrar(
                        vieja, new MovimientoCarroCommand(TipoMovimientoCarro.CARGA, TipoProducto.AA, 1, null, false)))
                .isInstanceOf(OperacionNoPermitidaException.class);

        when(movimientoRepository.findById(9L))
                .thenReturn(Optional.of(new MovimientoCarro(
                        9L, vieja, TipoMovimientoCarro.CARGA, null, TipoProducto.AA, 3, false, LocalDateTime.now())));
        assertThatThrownBy(() -> service.anular(9L)).isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void anularUnaCargaDevuelveElHuevoASuOrigen() {
        MovimientoCarro carga = guardado(1L, TipoMovimientoCarro.CARGA, 7L, 5);
        when(movimientoRepository.findById(1L)).thenReturn(Optional.of(carga));
        when(movimientoRepository.findByFecha(HOY)).thenReturn(List.of(carga));

        service.anular(1L);

        assertThat(minibodega.getStockAA()).isEqualTo(25);
        verify(movimientoRepository).deleteById(1L);
    }

    @Test
    void anularUnaDevolucionVuelveASacarElHuevoDelDestino() {
        MovimientoCarro dev = guardado(2L, TipoMovimientoCarro.DEVOLUCION, null, 6);
        when(movimientoRepository.findById(2L)).thenReturn(Optional.of(dev));
        when(movimientoRepository.findByFecha(HOY))
                .thenReturn(List.of(guardado(1L, TipoMovimientoCarro.CARGA, null, 10), dev));

        service.anular(2L);

        assertThat(bodega.getStockAA()).isEqualTo(44.0);
        verify(movimientoRepository).deleteById(2L);
    }
}
