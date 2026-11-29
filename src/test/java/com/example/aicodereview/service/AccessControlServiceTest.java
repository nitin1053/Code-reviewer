package com.example.aicodereview.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessControlServiceTest {
    @Test
    void requiresStrongConfiguredPassword() {
        AccessControlService missing = new AccessControlService("");
        AccessControlService tooShort = new AccessControlService("short-password");

        assertFalse(missing.isConfigured());
        assertFalse(tooShort.isConfigured());
        assertFalse(tooShort.matchesPassword("short-password"));
    }

    @Test
    void sessionIsValidUntilItIsInvalidated() {
        AccessControlService service = new AccessControlService("a-unique-password-longer-than-16");
        String session = service.createSession();

        assertTrue(service.isSessionValid(session));
        service.invalidateSession(session);
        assertFalse(service.isSessionValid(session));
    }
}
