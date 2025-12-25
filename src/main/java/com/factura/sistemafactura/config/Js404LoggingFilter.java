package com.factura.sistemafactura.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class Js404LoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(Js404LoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        filterChain.doFilter(request, response);
        if (response.getStatus() != HttpServletResponse.SC_NOT_FOUND) {
            return;
        }
        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/frontend/assets/js/") || !path.endsWith(".js")) {
            return;
        }
        String referer = request.getHeader("Referer");
        String userAgent = request.getHeader("User-Agent");
        log.warn("[JS_404] path={} referer={} userAgent={}", path, referer, userAgent);
    }
}
