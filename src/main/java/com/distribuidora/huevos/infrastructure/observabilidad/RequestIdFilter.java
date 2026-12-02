package com.distribuidora.huevos.infrastructure.observabilidad;

import com.distribuidora.huevos.infrastructure.security.LogSeguro;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Asigna un identificador a cada petición y registra una línea por llamada a la API.
 *
 * <ul>
 *   <li>Reutiliza la cabecera {@code X-Request-Id} si llega con un formato seguro; si no, genera uno.
 *   <li>Lo pone en el MDC ({@code requestId}) para que aparezca en todos los logs de la petición, y
 *       lo devuelve en la respuesta para poder cruzar un error del usuario con el log.
 *   <li>Para {@code /api/**} registra método, ruta, estado y duración. Nunca cabeceras, cuerpo ni
 *       query string (pueden llevar tokens o datos personales).
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String MDC_KEY = "requestId";
    public static final String HEADER = "X-Request-Id";

    private static final Logger log = LoggerFactory.getLogger(RequestIdFilter.class);
    private static final Pattern ID_SEGURO = Pattern.compile("[A-Za-z0-9-]{8,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = resolverId(request.getHeader(HEADER));
        long inicio = System.nanoTime();
        MDC.put(MDC_KEY, requestId);
        response.setHeader(HEADER, requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            String ruta = request.getRequestURI();
            if (ruta.startsWith("/api/")) {
                long ms = (System.nanoTime() - inicio) / 1_000_000;
                int estado = response.getStatus();
                if (estado >= 500) {
                    log.error("{} {} -> {} en {} ms", request.getMethod(), LogSeguro.limpiar(ruta), estado, ms);
                } else {
                    log.info("{} {} -> {} en {} ms", request.getMethod(), LogSeguro.limpiar(ruta), estado, ms);
                }
            }
            MDC.remove(MDC_KEY);
        }
    }

    static String resolverId(String recibido) {
        if (recibido != null && ID_SEGURO.matcher(recibido).matches()) {
            return recibido;
        }
        return UUID.randomUUID().toString();
    }
}
