package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.RegistrarMermaCommand;
import com.distribuidora.huevos.application.dto.response.MermaResponse;
import com.distribuidora.huevos.application.service.MermaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Huevo dañado o repuesto por el proveedor. Sin {@code fecha}: la jornada abierta. */
@RestController
@RequestMapping("/api/mermas")
public class MermaController {

    private final MermaService mermas;

    public MermaController(MermaService mermas) {
        this.mermas = mermas;
    }

    @GetMapping
    public List<MermaResponse> porFecha(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return mermas.consultar(fecha);
    }

    @PostMapping
    public ResponseEntity<MermaResponse> registrar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Valid @RequestBody RegistrarMermaCommand command) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mermas.registrar(fecha, command));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> anular(@PathVariable Long id) {
        mermas.anular(id);
        return ResponseEntity.noContent().build();
    }
}
