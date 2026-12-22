package com.krikbuzz.backend.auth;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    @Test
    void generatesAndParsesJwtWithRole() {
        JwtService jwtService = new JwtService("test-secret-key-at-least-32-characters-long!", 60_000);
        UserDocument user = new UserDocument("fan@example.com", "hash", "Arjun", Role.FAN, Instant.now());
        user.setId("user-123");

        String token = jwtService.generateToken(user);
        assertTrue(jwtService.isValid(token));

        AuthDtos.AuthUserPrincipal parsed = jwtService.parseToken(token);
        assertEquals("user-123", parsed.id());
        assertEquals("fan@example.com", parsed.email());
        assertEquals("Arjun", parsed.name());
        assertEquals(Role.FAN, parsed.role());

        assertFalse(jwtService.isValid(token + "tampered"));
    }
}
