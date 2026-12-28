package com.MCIT.ArchiveManagementSystem.security;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

/**
 * Blocks sign-in for 15 minutes after 5 wrong attempts.
 * Kept in memory: a backend restart clears all blocks.
 */
@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final long BLOCK_MS = 15 * 60 * 1000L;
    private static final int CLEANUP_SIZE = 10_000;

    private record Attempts(int count, long lastFailure) {
    }

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        Attempts a = attempts.get(key);
        return a != null && a.count() >= MAX_ATTEMPTS && !isExpired(a);
    }

    public void loginFailed(String key) {
        if (attempts.size() > CLEANUP_SIZE) {
            attempts.values().removeIf(this::isExpired);
        }
        attempts.compute(key, (k, a) -> new Attempts(
                a == null || isExpired(a) ? 1 : a.count() + 1,
                System.currentTimeMillis()));
    }

    public void loginSucceeded(String key) {
        attempts.remove(key);
    }

    private boolean isExpired(Attempts a) {
        return System.currentTimeMillis() - a.lastFailure() > BLOCK_MS;
    }
}
