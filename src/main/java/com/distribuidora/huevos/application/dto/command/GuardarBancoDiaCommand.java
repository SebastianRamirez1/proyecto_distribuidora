package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import java.math.BigDecimal;

/**
 * Los montos del banco los calcula el servidor. Solo la primera hoja de banco (sin día anterior
 * guardado) necesita el saldo inicial, tomado de la última hoja del cuaderno.
 */
public record GuardarBancoDiaCommand(
        @DecimalMin(value = "0", message = "El saldo inicial no puede ser negativo")
        @Digits(integer = 12, fraction = 2, message = "El saldo inicial admite hasta 12 enteros y 2 decimales")
        BigDecimal saldoInicial) {}
