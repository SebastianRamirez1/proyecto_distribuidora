package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.GuardarProveedorCommand;
import com.distribuidora.huevos.application.dto.command.MovimientoProveedorCommand;
import com.distribuidora.huevos.application.dto.response.MovimientoProveedorResponse;
import com.distribuidora.huevos.application.dto.response.ProveedorResponse;
import com.distribuidora.huevos.application.service.AnularMovimientoProveedorService;
import com.distribuidora.huevos.application.service.ConsultarProveedoresService;
import com.distribuidora.huevos.application.service.GuardarProveedorService;
import com.distribuidora.huevos.application.service.RegistrarMovimientoProveedorService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController {

    private final ConsultarProveedoresService consultar;
    private final GuardarProveedorService guardar;
    private final RegistrarMovimientoProveedorService registrar;
    private final AnularMovimientoProveedorService anular;

    public ProveedorController(
            ConsultarProveedoresService consultar,
            GuardarProveedorService guardar,
            RegistrarMovimientoProveedorService registrar,
            AnularMovimientoProveedorService anular) {
        this.consultar = consultar;
        this.guardar = guardar;
        this.registrar = registrar;
        this.anular = anular;
    }

    @GetMapping
    public List<ProveedorResponse> listar() {
        return consultar.listar();
    }

    @PostMapping
    public ResponseEntity<ProveedorResponse> crear(@Valid @RequestBody GuardarProveedorCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guardar.crear(command));
    }

    @PutMapping("/{id}")
    public ProveedorResponse actualizar(@PathVariable Long id, @Valid @RequestBody GuardarProveedorCommand command) {
        return guardar.actualizar(id, command);
    }

    @PostMapping("/{id}/desactivar")
    public ProveedorResponse desactivar(@PathVariable Long id) {
        return guardar.cambiarEstado(id, false);
    }

    @PostMapping("/{id}/activar")
    public ProveedorResponse activar(@PathVariable Long id) {
        return guardar.cambiarEstado(id, true);
    }

    @GetMapping("/{id}/movimientos")
    public List<MovimientoProveedorResponse> movimientos(@PathVariable Long id) {
        return consultar.movimientos(id);
    }

    @PostMapping("/{id}/cargos")
    public ResponseEntity<MovimientoProveedorResponse> cargo(
            @PathVariable Long id, @Valid @RequestBody MovimientoProveedorCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrar.cargo(id, command));
    }

    @PostMapping("/{id}/pagos")
    public ResponseEntity<MovimientoProveedorResponse> pago(
            @PathVariable Long id, @Valid @RequestBody MovimientoProveedorCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrar.pago(id, command));
    }

    /** Movimientos de todos los proveedores en la jornada indicada. */
    @GetMapping("/movimientos")
    public List<MovimientoProveedorResponse> movimientosDelDia(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return consultar.movimientosDelDia(fecha);
    }

    @DeleteMapping("/movimientos/{movimientoId}")
    public ResponseEntity<Void> anular(@PathVariable Long movimientoId) {
        anular.ejecutar(movimientoId);
        return ResponseEntity.noContent().build();
    }
}
