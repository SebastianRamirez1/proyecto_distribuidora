package com.distribuidora.huevos.infrastructure.controller;

import com.distribuidora.huevos.application.dto.command.LoginRequest;
import com.distribuidora.huevos.application.dto.response.AuthResponse;
import com.distribuidora.huevos.infrastructure.security.JwtUtil;
import com.distribuidora.huevos.infrastructure.security.LogSeguro;
import com.distribuidora.huevos.infrastructure.security.LoginRateLimiter;
import com.distribuidora.huevos.infrastructure.security.SecretoLocal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final JwtUtil jwtUtil;
    private final LoginRateLimiter rateLimiter;
    private final String appUsername;
    private final String appPassword;

    public AuthController(
            JwtUtil jwtUtil,
            LoginRateLimiter rateLimiter,
            @Value("${app.username}") String appUsername,
            @Value("${app.password:}") String appPassword,
            Environment env) {
        this.jwtUtil = jwtUtil;
        this.rateLimiter = rateLimiter;
        this.appUsername = appUsername;
        this.appPassword = SecretoLocal.resolver(appPassword, "APP_PASSWORD", 12, env, true);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String ip = resolverIp(httpRequest);

        // ── Rate limiting ─────────────────────────────────────────────────────
        if (!rateLimiter.permitir(ip)) {
            log.warn("[SECURITY] Login bloqueado por rate limit — IP: {}", LogSeguro.limpiar(ip));
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(GlobalExceptionHandler.problema(
                            HttpStatus.TOO_MANY_REQUESTS,
                            "Demasiados intentos",
                            "Demasiados intentos. Espera unos minutos e intenta de nuevo."));
        }

        // ── Validación de credenciales ────────────────────────────────────────
        // Comparación en tiempo constante: no filtra por tiempo cuántos caracteres coinciden.
        boolean usuarioOk = iguales(appUsername, request.getUsername());
        boolean passwordOk = iguales(appPassword, request.getPassword());
        if (!usuarioOk || !passwordOk) {
            log.warn(
                    "[SECURITY] Login fallido — IP: {}, usuario: '{}'",
                    LogSeguro.limpiar(ip),
                    LogSeguro.limpiar(request.getUsername()));
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(GlobalExceptionHandler.problema(
                            HttpStatus.UNAUTHORIZED, "Credenciales inválidas", "Usuario o contraseña incorrectos"));
        }

        // ── Login exitoso ─────────────────────────────────────────────────────
        rateLimiter.resetear(ip);
        log.info(
                "[SECURITY] Login exitoso — IP: {}, usuario: '{}'",
                LogSeguro.limpiar(ip),
                LogSeguro.limpiar(request.getUsername()));
        String token = jwtUtil.generarToken(request.getUsername());
        return ResponseEntity.ok(new AuthResponse(token, request.getUsername()));
    }

    private static boolean iguales(String esperado, String recibido) {
        if (recibido == null) {
            return false;
        }
        return MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8));
    }

    /** Resuelve la IP real considerando proxies (Railway usa proxy). */
    private static String resolverIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
