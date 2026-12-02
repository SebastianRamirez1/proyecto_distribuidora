package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Establece el stock exacto de cada tipo.
 * stockExtra y stockAA aceptan 0.5 para representar media canasta abierta.
 */
public class AjustarInventarioCommand {

    @DecimalMin(value = "0.0", message = "El stock EXTRA no puede ser negativo")
    @DecimalMax(value = "100000", message = "El stock es demasiado alto")
    private double stockExtra;

    @DecimalMin(value = "0.0", message = "El stock AA no puede ser negativo")
    @DecimalMax(value = "100000", message = "El stock es demasiado alto")
    private double stockAA;

    @Min(value = 0, message = "El stock A no puede ser negativo")
    @Max(value = 100000, message = "El stock es demasiado alto")
    private int stockA;

    @Min(value = 0, message = "El stock B no puede ser negativo")
    @Max(value = 100000, message = "El stock es demasiado alto")
    private int stockB;

    public AjustarInventarioCommand() {}

    public double getStockExtra() {
        return stockExtra;
    }

    public void setStockExtra(double stockExtra) {
        this.stockExtra = stockExtra;
    }

    public double getStockAA() {
        return stockAA;
    }

    public void setStockAA(double stockAA) {
        this.stockAA = stockAA;
    }

    public int getStockA() {
        return stockA;
    }

    public void setStockA(int stockA) {
        this.stockA = stockA;
    }

    public int getStockB() {
        return stockB;
    }

    public void setStockB(int stockB) {
        this.stockB = stockB;
    }
}
