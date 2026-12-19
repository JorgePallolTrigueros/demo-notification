package com.shoppingcart.notification.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Profile("externo")
public class ServiceKeyFilter extends OncePerRequestFilter {
    private final byte[] key;

    public ServiceKeyFilter(@Value("${notification.service-key}") String key) {
        if (key.isBlank()) {
            throw new IllegalStateException("Falta SERVICE_KEY para activar el perfil externo.");
        }
        this.key = key.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        String supplied = request.getHeader("X-Service-Key");
        if ("GET".equals(request.getMethod()) && "/".equals(request.getRequestURI())
                || supplied != null && MessageDigest.isEqual(key, supplied.getBytes(StandardCharsets.UTF_8))) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"Acceso de servicio requerido.\"}");
    }
}
