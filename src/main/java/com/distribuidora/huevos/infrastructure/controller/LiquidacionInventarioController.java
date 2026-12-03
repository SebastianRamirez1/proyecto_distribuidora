package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.GuardarLiquidacionInventarioCommand;
import com.distribuidora.huevos.application.dto.response.LiquidacionInventarioResponse;
import com.distribuidora.huevos.application.service.LiquidacionInventarioService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/liquidacion/inventario")
public class LiquidacionInventarioController {

    private final LiquidacionInventarioService service;

    public LiquidacionInventarioController(LiquidacionInventarioService service) {
        this.service = service;
    }

    @GetMapping
    public LiquidacionInventarioResponse consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return service.consultar(fecha);
    }

    /** Guarda (o reemplaza) el arqueo y los precios de esa jornada. */
    @PutMapping
    public LiquidacionInventarioResponse guardar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Valid @RequestBody GuardarLiquidacionInventarioCommand command) {
        return service.guardar(fecha, command);
    }
}
