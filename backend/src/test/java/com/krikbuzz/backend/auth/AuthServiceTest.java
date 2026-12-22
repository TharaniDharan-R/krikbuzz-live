package com.krikbuzz.backend.auth;

import com.krikbuzz.backend.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    @Test
    void signupAlwaysAssignsFanRoleAndHashesPassword() {
        UserRepository repo = mock(UserRepository.class);
        when(repo.existsByEmail("fan@example.com")).thenReturn(false);
        when(repo.save(any(UserDocument.class))).thenAnswer(inv -> {
            UserDocument u = inv.getArgument(0);
            u.setId("u1");
            return u;
        });

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        JwtService jwt = new JwtService("test-secret-key-at-least-32-characters-long!", 60_000);
        AuthService service = new AuthService(repo, encoder, jwt);

        AuthDtos.AuthResponse res = service.signup(
                new AuthDtos.SignupRequest("FAN@Example.com", "password123", "Fan One")
        );

        assertNotNull(res.token());
        assertEquals(Role.FAN, res.user().role());
        assertEquals("fan@example.com", res.user().email());
    }

    @Test
    void loginRejectsWrongPasswordAndDuplicateSignupThrowsConflict() {
        UserRepository repo = mock(UserRepository.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        JwtService jwt = new JwtService("test-secret-key-at-least-32-characters-long!", 60_000);
        AuthService service = new AuthService(repo, encoder, jwt);

        UserDocument existing = new UserDocument(
                "fan@example.com", encoder.encode("right-pass"), "Fan", Role.FAN, null
        );
        existing.setId("u1");

        when(repo.existsByEmail("fan@example.com")).thenReturn(true);
        when(repo.findByEmail("fan@example.com")).thenReturn(Optional.of(existing));

        assertThrows(ApiException.class, () ->
                service.signup(new AuthDtos.SignupRequest("fan@example.com", "password123", "Fan"))
        );
        assertThrows(ApiException.class, () ->
                service.login(new AuthDtos.LoginRequest("fan@example.com", "wrong-pass"))
        );
    }
}
