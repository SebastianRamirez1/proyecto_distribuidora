package com.distribuidora.huevos.application.dto.command;

import com.distribuidora.huevos.domain.enums.ConceptoHoja;
import com.distribuidora.huevos.domain.enums.TipoMovimientoMenuda;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Monedas que entraron a la menuda (ENTRA: pagaron con monedas) o que salieron (SALE: se cambiaron
 * por billetes). {@code lugar}: MENUDA_CONTADA (C), REGUERO (R) o MENUDA_ESTIMADA (monedas pequeñas).
 */
public record RegistrarMovimientoMenudaCommand(
        @NotNull(message = "Indica si las monedas entraron o salieron")
        TipoMovimientoMenuda tipo,

        @NotNull(message = "Indica dónde se guardaron o de dónde salieron las monedas")
        ConceptoHoja lugar,

        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
        @Digits(integer = 12, fraction = 2, message = "El monto admite hasta 12 enteros y 2 decimales")
        BigDecimal monto,

        @Size(max = 100, message = "La nota admite máximo 100 caracteres")
        String nota) {}
