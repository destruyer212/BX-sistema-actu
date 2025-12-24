package com.factura.sistemafactura.service.seguridad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    private final int maxAttempts;
    private final int lockMinutes;
    private final int windowMinutes;
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(
            @Value("${security.login.max-attempts:10}") int maxAttempts,
            @Value("${security.login.lock-minutes:15}") int lockMinutes,
            @Value("${security.login.window-minutes:15}") int windowMinutes) {
        this.maxAttempts = maxAttempts;
        this.lockMinutes = lockMinutes;
        this.windowMinutes = windowMinutes;
    }

    public boolean isBlocked(String key) {
        Attempt attempt = attempts.get(normalize(key));
        if (attempt == null) return false;
        if (attempt.lockedUntil != null && attempt.lockedUntil.isAfter(Instant.now())) {
            return true;
        }
        // limpiar bloqueo expirado o ventana expirada
        if (shouldReset(attempt)) {
            attempts.remove(normalize(key));
        }
        return false;
    }

    public void registerSuccess(String key) {
        attempts.remove(normalize(key));
    }

    public void registerFailure(String key) {
        String k = normalize(key);
        Attempt snapshot = attempts.compute(k, (__, current) -> {
            Instant now = Instant.now();
            if (current == null || shouldReset(current)) {
                current = new Attempt(0, now, null);
            }
            int count = current.count + 1;
            Instant lock = current.lockedUntil;
            if (count >= maxAttempts) {
                lock = now.plus(lockMinutes, ChronoUnit.MINUTES);
            }
            return new Attempt(count, current.firstAttemptAt, lock);
        });
        int remaining = Math.max(0, maxAttempts - snapshot.count);
        log.info("[AUTH_FAIL] user={}, ip={}, remaining={}, lockedUntil={}",
                extractUser(k), extractIp(k), remaining, snapshot.lockedUntil);
    }

    public int getRemainingAttempts(String key) {
        Attempt attempt = attempts.get(normalize(key));
        if (attempt == null || shouldReset(attempt)) return maxAttempts;
        int remaining = maxAttempts - attempt.count;
        return Math.max(0, remaining);
    }

    public int getLockMinutes() {
        return lockMinutes;
    }

    public Instant getLockedUntil(String key) {
        Attempt attempt = attempts.get(normalize(key));
        if (attempt == null) return null;
        return attempt.lockedUntil;
    }

    private String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase();
    }

    private boolean shouldReset(Attempt attempt) {
        if (attempt == null) {
            return true;
        }
        Instant now = Instant.now();
        if (attempt.lockedUntil != null && attempt.lockedUntil.isBefore(now)) {
            return true;
        }
        return attempt.firstAttemptAt != null
                && attempt.firstAttemptAt.plus(windowMinutes, ChronoUnit.MINUTES).isBefore(now);
    }

    private String extractUser(String key) {
        int idx = key.indexOf('|');
        return idx >= 0 ? key.substring(0, idx) : key;
    }

    private String extractIp(String key) {
        int idx = key.indexOf('|');
        return idx >= 0 && idx + 1 < key.length() ? key.substring(idx + 1) : "";
    }

    private static class Attempt {
        final int count;
        final Instant firstAttemptAt;
        final Instant lockedUntil;

        Attempt() {
            this(0, Instant.now(), null);
        }

        Attempt(int count, Instant firstAttemptAt, Instant lockedUntil) {
            this.count = count;
            this.firstAttemptAt = firstAttemptAt;
            this.lockedUntil = lockedUntil;
        }
    }
}
