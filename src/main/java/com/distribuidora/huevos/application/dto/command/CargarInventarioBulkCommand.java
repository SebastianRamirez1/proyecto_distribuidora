package com.distribuidora.huevos.application.dto.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public class CargarInventarioBulkCommand {

    @Min(value = 0, message = "La cantidad EXTRA no puede ser negativa")
    @Max(value = 100000, message = "La cantidad es demasiado alta")
    private int extra; // canastas EXTRA a agregar (0 = no agregar)

    @Min(value = 0, message = "La cantidad AA no puede ser negativa")
    @Max(value = 100000, message = "La cantidad es demasiado alta")
    private int aa; // canastas AA a agregar

    @Min(value = 0, message = "La cantidad A no puede ser negativa")
    @Max(value = 100000, message = "La cantidad es demasiado alta")
    private int a; // canastas A a agregar

    @Min(value = 0, message = "La cantidad B no puede ser negativa")
    @Max(value = 100000, message = "La cantidad es demasiado alta")
    private int b; // canastas B a agregar

    public CargarInventarioBulkCommand() {}

    public int getExtra() {
        return extra;
    }

    public void setExtra(int extra) {
        this.extra = extra;
    }

    public int getAa() {
        return aa;
    }

    public void setAa(int aa) {
        this.aa = aa;
    }

    public int getA() {
        return a;
    }

    public void setA(int a) {
        this.a = a;
    }

    public int getB() {
        return b;
    }

    public void setB(int b) {
        this.b = b;
    }
}
