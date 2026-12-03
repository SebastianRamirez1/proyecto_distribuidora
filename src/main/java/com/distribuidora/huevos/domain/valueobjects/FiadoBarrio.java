package com.distribuidora.huevos.domain.valueobjects;

/** Total del cuaderno de fiados de un barrio al cierre del día (nombre guardado como estaba). */
public record FiadoBarrio(Long barrioId, String barrio, Dinero total) {}
