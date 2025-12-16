package com.factura.sistemafactura.service.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private final int maxAttempts;
    private final int lockMinutes;
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(
            @Value("${security.login.max-attempts:5}") int maxAttempts,
            @Value("${security.login.lock-minutes:3}") int lockMinutes) {
        this.maxAttempts = maxAttempts;
        this.lockMinutes = lockMinutes;
    }

    public boolean isBlocked(String key) {
        Attempt attempt = attempts.get(normalize(key));
        if (attempt == null) return false;
        if (attempt.lockedUntil != null && attempt.lockedUntil.isAfter(Instant.now())) {
            return true;
        }
        // limpiar bloqueo expirado
        if (attempt.lockedUntil != null && attempt.lockedUntil.isBefore(Instant.now())) {
            attempts.remove(normalize(key));
        }
        return false;
    }

    public void registerSuccess(String key) {
        attempts.remove(normalize(key));
    }

    public void registerFailure(String key) {
        String k = normalize(key);
        attempts.compute(k, (__, current) -> {
            if (current == null) current = new Attempt();
            int count = current.count + 1;
            Instant lock = current.lockedUntil;
            if (count >= maxAttempts) {
                lock = Instant.now().plus(lockMinutes, ChronoUnit.MINUTES);
            }
            return new Attempt(count, lock);
        });
    }

    public int getRemainingAttempts(String key) {
        Attempt attempt = attempts.get(normalize(key));
        if (attempt == null) return maxAttempts;
        int remaining = maxAttempts - attempt.count;
        return Math.max(0, remaining);
    }

    public int getLockMinutes() {
        return lockMinutes;
    }

    private String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase();
    }

    private static class Attempt {
        final int count;
        final Instant lockedUntil;

        Attempt() {
            this(0, null);
        }

        Attempt(int count, Instant lockedUntil) {
            this.count = count;
            this.lockedUntil = lockedUntil;
        }
    }
}
