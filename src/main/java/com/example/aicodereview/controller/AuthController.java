package com.example.aicodereview.controller;

import com.example.aicodereview.service.AccessControlService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public static final String SESSION_COOKIE = "REVIEWLY_SESSION";

    private final AccessControlService accessControlService;

    public AuthController(AccessControlService accessControlService) {
        this.accessControlService = accessControlService;
    }

    @GetMapping("/session")
    public Map<String, Boolean> session(HttpServletRequest request) {
        return Map.of(
                "configured", accessControlService.isConfigured(),
                "authenticated", accessControlService.isSessionValid(readSessionId(request))
        );
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request
    ) {
        if (!accessControlService.isConfigured()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Set APP_ACCESS_PASSWORD to a unique password of at least 16 characters."));
        }
        if (!accessControlService.matchesPassword(loginRequest.password())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "That password is not correct."));
        }

        String sessionId = accessControlService.createSession();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, sessionCookie(sessionId, request, AccessControlService.SESSION_DURATION).toString())
                .body(Map.of("status", "authenticated"));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        accessControlService.invalidateSession(readSessionId(request));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, sessionCookie("", request, java.time.Duration.ZERO).toString())
                .body(Map.of("status", "signed out"));
    }

    private String readSessionId(HttpServletRequest request) {
        var cookie = WebUtils.getCookie(request, SESSION_COOKIE);
        return cookie == null ? null : cookie.getValue();
    }

    private ResponseCookie sessionCookie(String value, HttpServletRequest request, java.time.Duration maxAge) {
        return ResponseCookie.from(SESSION_COOKIE, value)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Strict")
                .path("/")
                .maxAge(maxAge)
                .build();
    }

    public record LoginRequest(@NotBlank @Size(max = 1024) String password) {
    }
}
