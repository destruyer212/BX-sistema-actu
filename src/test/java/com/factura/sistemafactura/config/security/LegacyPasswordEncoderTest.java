package com.factura.sistemafactura.config.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyPasswordEncoderTest {

    private final LegacyPasswordEncoder encoder = new LegacyPasswordEncoder();

    @Test
    void matchesPlaintextLegacy() {
        String raw = "plain123";
        assertTrue(encoder.matches(raw, raw));
    }

    @Test
    void matchesSha256HexLegacy() {
        String raw = "secret123";
        String sha = sha256Hex(raw);
        assertTrue(encoder.matches(raw, sha));
    }

    @Test
    void matchesPrefixedSha256HexLegacy() {
        String raw = "secret123";
        String sha = sha256Hex(raw);
        String prefixed = "{MpyN8SgakziYVYp4Ois5X4ioB27E0Y4qy+ZZMKf2VP0=}" + sha;
        assertTrue(encoder.matches(raw, prefixed));
    }

    @Test
    void matchesBcrypt() {
        String raw = "bcrypt123";
        String encoded = encoder.encode(raw);
        assertTrue(encoded.startsWith("$2"));
        assertTrue(encoder.matches(raw, encoded));
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
