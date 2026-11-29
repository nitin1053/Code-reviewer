package com.example.aicodereview.service;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AccessControlService {
    public static final Duration SESSION_DURATION = Duration.ofHours(12);
    private static final int MAX_SESSIONS = 10000;

    private final SecureRandom secureRandom = new SecureRandom();
    private final ConcurrentHashMap<String, Instant> sessions = new ConcurrentHashMap<>();

    public synchronized String createSession() {
        Instant now = Instant.now();
        sessions.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
        if (sessions.size() >= MAX_SESSIONS) {
            sessions.entrySet().stream()
                    .min(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .ifPresent(sessions::remove);
        }
        byte[] token = new byte[32];
        secureRandom.nextBytes(token);
        String sessionId = Base64.getUrlEncoder().withoutPadding().encodeToString(token);
        sessions.put(sessionId, now.plus(SESSION_DURATION));
        return sessionId;
    }

    public boolean isSessionValid(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            return false;
        }
        Instant expiry = sessions.get(sessionId);
        if (expiry == null) {
            return false;
        }
        if (!expiry.isAfter(Instant.now())) {
            sessions.remove(sessionId, expiry);
            return false;
        }
        return true;
    }

    public void invalidateSession(String sessionId) {
        if (sessionId != null) {
            sessions.remove(sessionId);
        }
    }
}
