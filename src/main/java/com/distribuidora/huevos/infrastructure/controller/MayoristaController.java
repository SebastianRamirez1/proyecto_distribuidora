package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.AbonoMayoristaCommand;
import com.distribuidora.huevos.application.dto.command.GuardarMayoristaCommand;
import com.distribuidora.huevos.application.dto.command.VentaMayoristaCommand;
import com.distribuidora.huevos.application.dto.response.MayoristaResponse;
import com.distribuidora.huevos.application.dto.response.MovimientoMayoristaResponse;
import com.distribuidora.huevos.application.service.AnularMovimientoMayoristaService;
import com.distribuidora.huevos.application.service.ConsultarMayoristasService;
import com.distribuidora.huevos.application.service.GuardarMayoristaService;
import com.distribuidora.huevos.application.service.RegistrarMovimientoMayoristaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mayoristas")
public class MayoristaController {

    private final ConsultarMayoristasService consultar;
    private final GuardarMayoristaService guardar;
    private final RegistrarMovimientoMayoristaService registrar;
    private final AnularMovimientoMayoristaService anular;

    public MayoristaController(
            ConsultarMayoristasService consultar,
            GuardarMayoristaService guardar,
            RegistrarMovimientoMayoristaService registrar,
            AnularMovimientoMayoristaService anular) {
        this.consultar = consultar;
        this.guardar = guardar;
        this.registrar = registrar;
        this.anular = anular;
    }

    @GetMapping
    public List<MayoristaResponse> listar() {
        return consultar.listar();
    }

    @PostMapping
    public ResponseEntity<MayoristaResponse> crear(@Valid @RequestBody GuardarMayoristaCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guardar.crear(command));
    }

    @PutMapping("/{id}")
    public MayoristaResponse actualizar(@PathVariable Long id, @Valid @RequestBody GuardarMayoristaCommand command) {
        return guardar.actualizar(id, command);
    }

    @PostMapping("/{id}/desactivar")
    public MayoristaResponse desactivar(@PathVariable Long id) {
        return guardar.cambiarEstado(id, false);
    }

    @PostMapping("/{id}/activar")
    public MayoristaResponse activar(@PathVariable Long id) {
        return guardar.cambiarEstado(id, true);
    }

    @GetMapping("/{id}/movimientos")
    public List<MovimientoMayoristaResponse> movimientos(@PathVariable Long id) {
        return consultar.movimientos(id);
    }

    @PostMapping("/{id}/ventas")
    public ResponseEntity<MovimientoMayoristaResponse> venta(
            @PathVariable Long id, @Valid @RequestBody VentaMayoristaCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrar.venta(id, command));
    }

    @PostMapping("/{id}/abonos")
    public ResponseEntity<MovimientoMayoristaResponse> abono(
            @PathVariable Long id, @Valid @RequestBody AbonoMayoristaCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrar.abono(id, command));
    }

    /** Movimientos de todos los mayoristas en la jornada indicada. */
    @GetMapping("/movimientos")
    public List<MovimientoMayoristaResponse> movimientosDelDia(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return consultar.movimientosDelDia(fecha);
    }

    @DeleteMapping("/movimientos/{movimientoId}")
    public ResponseEntity<Void> anular(@PathVariable Long movimientoId) {
        anular.ejecutar(movimientoId);
        return ResponseEntity.noContent().build();
    }
}
