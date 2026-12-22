package com.krikbuzz.backend.chat;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ChatRateLimiterTest {

    @Test
    void enforcesFiveMessagesPerTenSeconds() {
        ChatRateLimiter limiter = new ChatRateLimiter();
        Instant t0 = Instant.parse("2026-12-22T10:00:00Z");

        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.allowAt("user-1", t0.plusSeconds(i)), "Message " + (i + 1) + " should pass");
        }
        assertFalse(limiter.allowAt("user-1", t0.plusSeconds(6)), "6th message within 10s must be blocked");

        // Different user has independent quota
        assertTrue(limiter.allowAt("user-2", t0.plusSeconds(6)));

        // After 10 seconds pass since the first message, window frees a slot
        assertTrue(limiter.allowAt("user-1", t0.plusSeconds(11)));
    }
}
