package com.factura.sistemafactura.config.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Arrays;
import java.util.stream.Collectors;

@Component
public class SecurityStartupLogger {

    private static final Logger log = LoggerFactory.getLogger(SecurityStartupLogger.class);

    private final Environment environment;

    public SecurityStartupLogger(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void logSecurityConfig() {
        String expiration = environment.getProperty("app.security.jwt.expiration", "43200000");
        String cookieSecure = environment.getProperty("app.security.cookie.secure", "true");
        String corsOrigins = environment.getProperty("app.security.cors.allowed-origins", "");
        String origins = Arrays.stream(corsOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(","));
        log.info("[SECURITY] jwtExpirationMs={}, cookieSecure={}, sameSite=Strict, corsOrigins={}",
                expiration, cookieSecure, origins.isBlank() ? "(none)" : origins);
    }
}
