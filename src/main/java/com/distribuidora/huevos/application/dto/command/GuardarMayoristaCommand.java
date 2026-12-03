package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Alta o edición de un mayorista. {@code saldoInicial} solo se usa al crearlo. */
public record GuardarMayoristaCommand(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre admite máximo 100 caracteres")
        String nombre,

        @Size(max = 300, message = "Las notas admiten máximo 300 caracteres")
        String notas,

        @DecimalMin(value = "0", message = "El saldo inicial no puede ser negativo")
        @Digits(integer = 12, fraction = 2, message = "El saldo admite hasta 12 enteros y 2 decimales")
        BigDecimal saldoInicial) {}
