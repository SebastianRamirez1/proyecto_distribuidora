package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.GuardarBancoDiaCommand;
import com.distribuidora.huevos.application.dto.response.BancoDiaResponse;
import com.distribuidora.huevos.application.service.BancoDiaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

/** Hoja de banco del día. */
@RestController
@RequestMapping("/api/banco")
public class BancoController {

    private final BancoDiaService service;

    public BancoController(BancoDiaService service) {
        this.service = service;
    }

    @GetMapping
    public BancoDiaResponse consultar(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return service.consultar(fecha);
    }

    /** Guarda (o recalcula) la hoja de banco de esa jornada con los datos registrados. */
    @PutMapping
    public BancoDiaResponse guardar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Valid @RequestBody GuardarBancoDiaCommand command) {
        return service.guardar(fecha, command);
    }
}
