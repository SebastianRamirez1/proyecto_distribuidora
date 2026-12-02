package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.domain.exceptions.*;
import com.distribuidora.huevos.infrastructure.observabilidad.RequestIdFilter;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce excepciones a respuestas de error con formato Problem Details (RFC 9457).
 *
 * <p>Las excepciones estándar de Spring MVC (parámetro faltante, tipo inválido, JSON ilegible,
 * ruta inexistente, método no permitido…) las resuelve {@link ResponseEntityExceptionHandler}
 * con su código correcto (400, 404, 405…) en vez de caer en el 500 genérico.
 *
 * <p>Toda respuesta lleva además la propiedad {@code mensaje} (igual a {@code detail}), que es la
 * que lee el frontend. Nunca se devuelven trazas, SQL ni el mensaje de una excepción inesperada.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Propiedad que el frontend usa para mostrar el error. */
    static final String MENSAJE = "mensaje";

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ProblemDetail handleNotFound(RecursoNoEncontradoException ex) {
        return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage());
    }

    @ExceptionHandler({
        StockInsuficienteException.class,
        ClienteIncompletoException.class,
        PrecioInvalidoException.class,
        CantidadInvalidaException.class,
        VentaOperacionException.class
    })
    public ProblemDetail handleBadRequest(RuntimeException ex) {
        return problema(HttpStatus.BAD_REQUEST, "Solicitud inválida", ex.getMessage());
    }

    @ExceptionHandler(OperacionNoPermitidaException.class)
    public ProblemDetail handleConflict(OperacionNoPermitidaException ex) {
        return problema(HttpStatus.CONFLICT, "Operación no permitida", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        return problema(HttpStatus.BAD_REQUEST, "Solicitud inválida", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneric(Exception ex) {
        log.error("[500] {}", ex.getClass().getSimpleName(), ex);
        ProblemDetail pd = problema(
                HttpStatus.INTERNAL_SERVER_ERROR, "Error interno", "Error interno del servidor. Intenta de nuevo.");
        // Permite cruzar el reporte del usuario con el log sin exponer detalles internos
        String requestId = MDC.get(RequestIdFilter.MDC_KEY);
        if (requestId != null) {
            pd.setProperty("requestId", requestId);
        }
        return pd;
    }

    /** Errores de Bean Validation: lista los campos y sus mensajes. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detalle = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.warn(
                "[VALIDACION] {} campo(s) inválido(s): {}",
                ex.getBindingResult().getFieldErrorCount(),
                ex.getBindingResult().getFieldErrors().stream()
                        .map(e -> e.getField())
                        .collect(Collectors.joining(",")));
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "Datos inválidos", detalle);
        return handleExceptionInternal(ex, pd, headers, status, request);
    }

    /** Añade {@code mensaje} a los ProblemDetail que genera Spring para sus propias excepciones. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail pd
                && (pd.getProperties() == null || !pd.getProperties().containsKey(MENSAJE))) {
            pd.setProperty(MENSAJE, pd.getDetail() != null ? pd.getDetail() : pd.getTitle());
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    static ProblemDetail problema(HttpStatus status, String titulo, String detalle) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detalle);
        pd.setTitle(titulo);
        pd.setProperty(MENSAJE, detalle);
        return pd;
    }
}
