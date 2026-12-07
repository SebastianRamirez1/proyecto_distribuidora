package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.RegistrarRetiroCommand;
import com.distribuidora.huevos.application.dto.response.RetiroResponse;
import com.distribuidora.huevos.application.service.RetiroService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Retiros y otros pagos del dueño, por jornada. */
@RestController
@RequestMapping("/api/retiros")
public class RetiroController {

    private final RetiroService retiros;

    public RetiroController(RetiroService retiros) {
        this.retiros = retiros;
    }

    @GetMapping
    public List<RetiroResponse> porFecha(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return retiros.consultar(fecha);
    }

    @PostMapping
    public ResponseEntity<RetiroResponse> registrar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Valid @RequestBody RegistrarRetiroCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(retiros.registrar(fecha, command));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        retiros.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
