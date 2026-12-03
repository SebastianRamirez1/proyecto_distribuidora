package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.GuardarHojaLiquidacionCommand;
import com.distribuidora.huevos.application.dto.response.HojaLiquidacionResponse;
import com.distribuidora.huevos.application.service.HojaLiquidacionService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

/** Hoja de liquidación del día: el total que debe cuadrar con el día anterior. */
@RestController
@RequestMapping("/api/hoja-liquidacion")
public class HojaLiquidacionController {

    private final HojaLiquidacionService service;

    public HojaLiquidacionController(HojaLiquidacionService service) {
        this.service = service;
    }

    @GetMapping
    public HojaLiquidacionResponse consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return service.consultar(fecha);
    }

    /** Guarda la hoja con la menuda escrita y los demás bloques tal como están guardados ese día. */
    @PutMapping
    public HojaLiquidacionResponse guardar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Valid @RequestBody GuardarHojaLiquidacionCommand command) {
        return service.guardar(fecha, command);
    }
}
