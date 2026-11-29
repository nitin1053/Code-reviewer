package com.example.aicodereview.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessControlServiceTest {
    @Test
    void createsDistinctSessionsAndInvalidatesThem() {
        AccessControlService service = new AccessControlService();
        String firstSession = service.createSession();
        String secondSession = service.createSession();

        assertNotEquals(firstSession, secondSession);
        assertTrue(service.isSessionValid(firstSession));
        service.invalidateSession(firstSession);
        assertFalse(service.isSessionValid(firstSession));
        assertTrue(service.isSessionValid(secondSession));
    }
}
