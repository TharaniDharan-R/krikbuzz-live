package com.krikbuzz.backend.match;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Provides a per-match fair ReentrantLock so delivery generation and prediction
 * locking never race against each other on a single backend instance.
 */
@Component
public class MatchLockManager {

    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    public ReentrantLock getLock(String matchId) {
        return locks.computeIfAbsent(matchId, id -> new ReentrantLock(true));
    }
}
