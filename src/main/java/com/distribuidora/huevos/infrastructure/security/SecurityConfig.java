package com.distribuidora.huevos.infrastructure.security;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    /** Origen(es) permitidos para CORS. En prod = dominio real de Railway. */
    @Value("${app.allowed-origin:http://localhost:5173}")
    private String allowedOrigin;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                // Deshabilitamos formLogin y httpBasic para evitar que Spring Security
                // registre handlers en /login y /logout que producen 500 al no tener
                // una vista configurada (usamos JWT, no sesiones).
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // ── Cabeceras de seguridad HTTP ───────────────────────────────────
                .headers(
                        headers -> headers
                                // Evita que el browser interprete el Content-Type distinto al declarado
                                .contentTypeOptions(opts -> {})
                                // Evita que la app sea embebida en iframes (clickjacking)
                                .frameOptions(frame -> frame.deny())
                                // Fuerza HTTPS en el browser durante 1 año (Railway ya usa TLS)
                                .httpStrictTransportSecurity(
                                        hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000))
                                // Limita qué información se envía en el header Referer
                                .referrerPolicy(ref -> ref.policy(
                                        ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                                // Content-Security-Policy: permite recursos solo del propio origen
                                .contentSecurityPolicy(
                                        csp -> csp.policyDirectives(
                                                "default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self'")))
                .authorizeHttpRequests(auth -> auth
                        // Endpoints públicos
                        .requestMatchers(HttpMethod.POST, "/api/auth/login")
                        .permitAll()
                        .requestMatchers("/api/health")
                        .permitAll()
                        // Recursos estáticos del frontend (SPA)
                        .requestMatchers("/", "/index.html", "/assets/**", "/favicon.ico", "/vite.svg")
                        .permitAll()
                        // Todo lo demás en /api requiere autenticación
                        .requestMatchers("/api/**")
                        .authenticated()
                        // Cualquier otra ruta (SPA client-side routing) → pública
                        .anyRequest()
                        .permitAll())
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/problem+json;charset=UTF-8");
                    response.getWriter()
                            .write("{\"type\":\"about:blank\",\"title\":\"No autenticado\",\"status\":401,"
                                    + "\"detail\":\"Sesión expirada. Inicia sesión nuevamente.\","
                                    + "\"mensaje\":\"Sesión expirada. Inicia sesión nuevamente.\"}");
                }))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // Origen configurado + wildcard Railway como respaldo para cubrir
        // variaciones de URL introducidas por el proxy interno de Railway.
        // El comodín solo aplica a subdominios de railway.app, no abre a internet.
        config.setAllowedOriginPatterns(List.of(allowedOrigin, "https://*.railway.app"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
