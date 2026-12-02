package com.distribuidora.huevos.infrastructure.security;

/**
 * Prepara valores que vienen del cliente (usuario, IP, ruta) para escribirlos en el log.
 *
 * <p>Evita la inyección en logs (CWE-117): un salto de línea en el valor permitiría falsificar
 * líneas completas del log. Reemplaza saltos de línea y demás caracteres de control por {@code _}
 * y recorta valores muy largos.
 */
public final class LogSeguro {

    static final int LONGITUD_MAXIMA = 200;

    private LogSeguro() {}

    public static String limpiar(String valor) {
        if (valor == null) {
            return "null";
        }
        String limpio = valor.replace('\n', '_').replace('\r', '_').replaceAll("\\p{Cntrl}", "_");
        if (limpio.length() > LONGITUD_MAXIMA) {
            return limpio.substring(0, LONGITUD_MAXIMA) + "…";
        }
        return limpio;
    }
}
