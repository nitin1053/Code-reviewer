package com.example.aicodereview.controller;

import com.example.aicodereview.service.AccessControlService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

import java.util.Map;

@RestController
@RequestMapping("/api/session")
public class VisitorSessionController {
    public static final String SESSION_COOKIE = "REVIEWLY_SESSION";

    private final AccessControlService accessControlService;

    public VisitorSessionController(AccessControlService accessControlService) {
        this.accessControlService = accessControlService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Boolean>> session(HttpServletRequest request) {
        var cookie = WebUtils.getCookie(request, SESSION_COOKIE);
        String sessionId = cookie == null ? null : cookie.getValue();
        if (!accessControlService.isSessionValid(sessionId)) {
            sessionId = accessControlService.createSession();
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, sessionCookie(sessionId, request).toString())
                    .header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .body(Map.of("active", true));
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(Map.of("active", true));
    }

    private ResponseCookie sessionCookie(String value, HttpServletRequest request) {
        return ResponseCookie.from(SESSION_COOKIE, value)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Strict")
                .path("/")
                .maxAge(AccessControlService.SESSION_DURATION)
                .build();
    }
}
