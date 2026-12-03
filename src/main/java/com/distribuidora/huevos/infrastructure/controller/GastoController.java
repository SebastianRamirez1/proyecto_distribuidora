package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.RegistrarGastoCommand;
import com.distribuidora.huevos.application.dto.response.GastoResponse;
import com.distribuidora.huevos.application.service.ConsultarGastosService;
import com.distribuidora.huevos.application.service.EliminarGastoService;
import com.distribuidora.huevos.application.service.RegistrarGastoService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/gastos")
public class GastoController {

    private final RegistrarGastoService registrar;
    private final ConsultarGastosService consultar;
    private final EliminarGastoService eliminar;

    public GastoController(
            RegistrarGastoService registrar, ConsultarGastosService consultar, EliminarGastoService eliminar) {
        this.registrar = registrar;
        this.consultar = consultar;
        this.eliminar = eliminar;
    }

    /** Gastos de la jornada con la fecha indicada. */
    @GetMapping
    public ResponseEntity<List<GastoResponse>> porFecha(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(consultar.ejecutar(fecha));
    }

    @PostMapping
    public ResponseEntity<GastoResponse> registrar(@Valid @RequestBody RegistrarGastoCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrar.ejecutar(command));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        eliminar.ejecutar(id);
        return ResponseEntity.noContent().build();
    }
}
