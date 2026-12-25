package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.RegistrarMovimientoMenudaCommand;
import com.distribuidora.huevos.application.dto.response.MovimientoMenudaResponse;
import com.distribuidora.huevos.application.service.MenudaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Pagos en monedas y cambios de monedas por billetes, por jornada. */
@RestController
@RequestMapping("/api/menuda")
public class MenudaController {

    private final MenudaService menuda;

    public MenudaController(MenudaService menuda) {
        this.menuda = menuda;
    }

    @GetMapping
    public List<MovimientoMenudaResponse> porFecha(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return menuda.consultar(fecha);
    }

    @PostMapping
    public ResponseEntity<MovimientoMenudaResponse> registrar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Valid @RequestBody RegistrarMovimientoMenudaCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(menuda.registrar(fecha, command));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        menuda.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
