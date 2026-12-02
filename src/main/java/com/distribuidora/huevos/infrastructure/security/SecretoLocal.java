package com.distribuidora.huevos.infrastructure.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Resuelve un secreto de configuración sin dejar valores por defecto en el código.
 *
 * <ul>
 *   <li>Si la variable de entorno trae valor, se usa tal cual.</li>
 *   <li>Si está vacía en desarrollo, se genera uno aleatorio en cada arranque.</li>
 *   <li>Si está vacía con el perfil {@code prod} activo, el arranque falla.</li>
 * </ul>
 */
public final class SecretoLocal {

    private static final Logger log = LoggerFactory.getLogger(SecretoLocal.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private SecretoLocal() {
    }

    /**
     * @param valor     valor configurado (puede ser nulo o vacío)
     * @param variable  nombre de la variable de entorno, para los mensajes
     * @param bytes     bytes aleatorios a generar si falta
     * @param env       entorno de Spring, para saber si estamos en prod
     * @param mostrar   si el valor generado se imprime en el log (solo para la
     *                  contraseña de desarrollo, que hace falta para entrar)
     */
    public static String resolver(String valor, String variable, int bytes,
                                  Environment env, boolean mostrar) {
        if (valor != null && !valor.isBlank()) {
            return valor;
        }
        if (env.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException(
                    "Falta la variable de entorno " + variable + " (obligatoria en prod)");
        }
        byte[] buffer = new byte[bytes];
        RANDOM.nextBytes(buffer);
        String generado = HexFormat.of().formatHex(buffer);
        if (mostrar) {
            log.warn("{} no está definida. Valor generado para esta ejecución: {}", variable, generado);
        } else {
            log.warn("{} no está definida. Se generó un valor aleatorio para esta ejecución.", variable);
        }
        return generado;
    }
}
