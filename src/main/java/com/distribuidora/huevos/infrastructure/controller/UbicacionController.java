package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.GuardarUbicacionCommand;
import com.distribuidora.huevos.application.dto.command.MovimientoUbicacionCommand;
import com.distribuidora.huevos.application.dto.response.MovimientoUbicacionResponse;
import com.distribuidora.huevos.application.dto.response.UbicacionResponse;
import com.distribuidora.huevos.application.service.ConsultarUbicacionesService;
import com.distribuidora.huevos.application.service.GuardarUbicacionService;
import com.distribuidora.huevos.application.service.MovimientoUbicacionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ubicaciones")
public class UbicacionController {

    private final ConsultarUbicacionesService consultar;
    private final GuardarUbicacionService guardar;
    private final MovimientoUbicacionService movimientos;

    public UbicacionController(
            ConsultarUbicacionesService consultar,
            GuardarUbicacionService guardar,
            MovimientoUbicacionService movimientos) {
        this.consultar = consultar;
        this.guardar = guardar;
        this.movimientos = movimientos;
    }

    @GetMapping
    public List<UbicacionResponse> listar() {
        return consultar.listar();
    }

    @PostMapping
    public ResponseEntity<UbicacionResponse> crear(@Valid @RequestBody GuardarUbicacionCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guardar.crear(command));
    }

    @PutMapping("/{id}")
    public UbicacionResponse renombrar(@PathVariable Long id, @Valid @RequestBody GuardarUbicacionCommand command) {
        return guardar.renombrar(id, command);
    }

    @PostMapping("/{id}/desactivar")
    public UbicacionResponse desactivar(@PathVariable Long id) {
        return guardar.cambiarEstado(id, false);
    }

    @PostMapping("/{id}/activar")
    public UbicacionResponse activar(@PathVariable Long id) {
        return guardar.cambiarEstado(id, true);
    }

    @GetMapping("/{id}/movimientos")
    public List<MovimientoUbicacionResponse> movimientos(@PathVariable Long id) {
        return consultar.movimientos(id);
    }

    @PostMapping("/{id}/movimientos")
    public ResponseEntity<MovimientoUbicacionResponse> registrar(
            @PathVariable Long id, @Valid @RequestBody MovimientoUbicacionCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(movimientos.registrar(id, command));
    }

    @DeleteMapping("/movimientos/{movimientoId}")
    public ResponseEntity<Void> anular(@PathVariable Long movimientoId) {
        movimientos.anular(movimientoId);
        return ResponseEntity.noContent().build();
    }
}
