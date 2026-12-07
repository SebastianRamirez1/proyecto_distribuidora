package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.GuardarBarrioRutaCommand;
import com.distribuidora.huevos.application.dto.command.GuardarCierreRutaCommand;
import com.distribuidora.huevos.application.dto.command.MovimientoCarroCommand;
import com.distribuidora.huevos.application.dto.response.BarrioRutaResponse;
import com.distribuidora.huevos.application.dto.response.CarroRutaResponse;
import com.distribuidora.huevos.application.dto.response.CierreRutaResponse;
import com.distribuidora.huevos.application.service.BarrioRutaService;
import com.distribuidora.huevos.application.service.CarroRutaService;
import com.distribuidora.huevos.application.service.CierreRutaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Barrios de la ruta, cierre diario y carro de la ruta. */
@RestController
@RequestMapping("/api/ruta")
public class RutaController {

    private final BarrioRutaService barrios;
    private final CierreRutaService cierres;
    private final CarroRutaService carro;

    public RutaController(BarrioRutaService barrios, CierreRutaService cierres, CarroRutaService carro) {
        this.barrios = barrios;
        this.cierres = cierres;
        this.carro = carro;
    }

    @GetMapping("/barrios")
    public List<BarrioRutaResponse> listarBarrios() {
        return barrios.listar();
    }

    @PostMapping("/barrios")
    public ResponseEntity<BarrioRutaResponse> crearBarrio(@Valid @RequestBody GuardarBarrioRutaCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(barrios.crear(command));
    }

    @PutMapping("/barrios/{id}")
    public BarrioRutaResponse renombrarBarrio(
            @PathVariable Long id, @Valid @RequestBody GuardarBarrioRutaCommand command) {
        return barrios.renombrar(id, command);
    }

    @PostMapping("/barrios/{id}/desactivar")
    public BarrioRutaResponse desactivarBarrio(@PathVariable Long id) {
        return barrios.cambiarEstado(id, false);
    }

    @PostMapping("/barrios/{id}/activar")
    public BarrioRutaResponse activarBarrio(@PathVariable Long id) {
        return barrios.cambiarEstado(id, true);
    }

    @GetMapping("/cierre")
    public CierreRutaResponse consultarCierre(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return cierres.consultar(fecha);
    }

    /** Guarda (o reemplaza) lo que entregó la ruta en esa jornada. */
    @PutMapping("/cierre")
    public CierreRutaResponse guardarCierre(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Valid @RequestBody GuardarCierreRutaCommand command) {
        return cierres.guardar(fecha, command);
    }

    /** Cargas y devoluciones del carro en esa jornada, con lo vendido por tipo. */
    @GetMapping("/carro")
    public CarroRutaResponse consultarCarro(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return carro.consultar(fecha);
    }

    @PostMapping("/carro")
    public ResponseEntity<CarroRutaResponse> registrarEnCarro(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Valid @RequestBody MovimientoCarroCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(carro.registrar(fecha, command));
    }

    @DeleteMapping("/carro/{movimientoId}")
    public CarroRutaResponse anularDelCarro(@PathVariable Long movimientoId) {
        return carro.anular(movimientoId);
    }
}
