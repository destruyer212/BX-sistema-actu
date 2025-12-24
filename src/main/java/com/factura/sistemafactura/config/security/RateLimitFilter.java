package com.factura.sistemafactura.config.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_SECONDS = 60;
    private static final int LOGIN_LIMIT = 10;
    private static final int UPLOAD_LIMIT = 60;
    private static final int SUNAT_LIMIT = 30;

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();
        if (path == null) {
            filterChain.doFilter(request, response);
            return;
        }

        RateRule rule = resolveRule(path, request);
        if (rule == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!allowRequest(rule.key, rule.limit)) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"status\":429,\"message\":\"TOO_MANY_REQUESTS\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private RateRule resolveRule(String path, HttpServletRequest request) {
        if (path.equals("/api/login")) {
            return new RateRule(buildKey("login", resolveIp(request)), LOGIN_LIMIT);
        }
        if (path.startsWith("/api/upload/")) {
            return new RateRule(buildKey("upload", resolveUserOrIp(request)), UPLOAD_LIMIT);
        }
        if (path.contains("/enviar-sunat")) {
            return new RateRule(buildKey("sunat", resolveUserOrIp(request)), SUNAT_LIMIT);
        }
        return null;
    }

    private boolean allowRequest(String key, int limit) {
        Instant now = Instant.now();
        Bucket bucket = buckets.compute(key, (__, current) -> {
            if (current == null || current.windowStart.plusSeconds(WINDOW_SECONDS).isBefore(now)) {
                return new Bucket(now, 1);
            }
            return new Bucket(current.windowStart, current.count + 1);
        });
        cleanup(now);
        return bucket.count <= limit;
    }

    private void cleanup(Instant now) {
        buckets.entrySet().removeIf(e -> e.getValue().windowStart.plusSeconds(WINDOW_SECONDS).isBefore(now));
    }

    private String resolveUserOrIp(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null) {
            return auth.getName();
        }
        return resolveIp(request);
    }

    private String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String buildKey(String prefix, String identifier) {
        return prefix + ":" + (identifier == null ? "unknown" : identifier);
    }

    private static class Bucket {
        final Instant windowStart;
        final int count;

        Bucket(Instant windowStart, int count) {
            this.windowStart = windowStart;
            this.count = count;
        }
    }

    private static class RateRule {
        final String key;
        final int limit;

        RateRule(String key, int limit) {
            this.key = key;
            this.limit = limit;
        }
    }
}
