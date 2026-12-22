package com.krikbuzz.backend.chat;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding-window in-memory rate limiter: max 5 messages per 10 seconds per user.
 * For multi-instance deployments, replace with a Redis sorted set or Lua token bucket.
 */
@Component
public class ChatRateLimiter {

    public static final int MAX_MESSAGES = 5;
    public static final Duration WINDOW = Duration.ofSeconds(10);

    private final ConcurrentHashMap<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    public boolean allow(String userId) {
        return allowAt(userId, Instant.now());
    }

    boolean allowAt(String userId, Instant now) {
        Deque<Instant> timestamps = buckets.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (timestamps) {
            Instant cutoff = now.minus(WINDOW);
            while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= MAX_MESSAGES) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }
}
