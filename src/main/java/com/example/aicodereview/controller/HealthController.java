package com.example.aicodereview.controller;

import com.example.aicodereview.config.GroqProperties;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {
    private final GroqProperties groqProperties;

    public HealthController(GroqProperties groqProperties) {
        this.groqProperties = groqProperties;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "ok",
                "groqConfigured", StringUtils.hasText(groqProperties.getApiKey()),
                "model", groqProperties.getChatModel()
        );
    }
}
