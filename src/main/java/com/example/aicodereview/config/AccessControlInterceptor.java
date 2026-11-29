package com.example.aicodereview.config;

import com.example.aicodereview.controller.VisitorSessionController;
import com.example.aicodereview.service.AccessControlService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.WebUtils;

import java.io.IOException;
import java.util.Map;

@Component
public class AccessControlInterceptor implements HandlerInterceptor {
    private final AccessControlService accessControlService;
    private final ObjectMapper objectMapper;

    public AccessControlInterceptor(AccessControlService accessControlService, ObjectMapper objectMapper) {
        this.accessControlService = accessControlService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        var cookie = WebUtils.getCookie(request, VisitorSessionController.SESSION_COOKIE);
        if (cookie != null && accessControlService.isSessionValid(cookie.getValue())) {
            return true;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Map.of("error", "Open the site to start a visitor session."));
        return false;
    }
}
