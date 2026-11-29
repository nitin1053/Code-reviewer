package com.example.aicodereview.controller;

import com.example.aicodereview.config.GroqProperties;
import com.example.aicodereview.service.AccessControlService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {
    private final GroqProperties groqProperties;
    private final AccessControlService accessControlService;

    public HealthController(GroqProperties groqProperties, AccessControlService accessControlService) {
        this.groqProperties = groqProperties;
        this.accessControlService = accessControlService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "ok",
                "groqConfigured", StringUtils.hasText(groqProperties.getApiKey()),
                "model", groqProperties.getChatModel(),
                "accessControlConfigured", accessControlService.isConfigured()
        );
    }
}
