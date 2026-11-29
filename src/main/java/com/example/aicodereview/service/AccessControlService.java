package com.example.aicodereview.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AccessControlService {
    public static final Duration SESSION_DURATION = Duration.ofHours(12);

    private final String accessPassword;
    private final SecureRandom secureRandom = new SecureRandom();
    private final ConcurrentHashMap<String, Instant> sessions = new ConcurrentHashMap<>();

    public AccessControlService(@Value("${app.access-password:}") String accessPassword) {
        this.accessPassword = accessPassword;
    }

    public boolean isConfigured() {
        return StringUtils.hasText(accessPassword) && accessPassword.length() >= 16;
    }

    public boolean matchesPassword(String candidate) {
        return isConfigured()
                && candidate != null
                && MessageDigest.isEqual(
                        accessPassword.getBytes(StandardCharsets.UTF_8),
                        candidate.getBytes(StandardCharsets.UTF_8)
                );
    }

    public String createSession() {
        Instant now = Instant.now();
        sessions.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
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
