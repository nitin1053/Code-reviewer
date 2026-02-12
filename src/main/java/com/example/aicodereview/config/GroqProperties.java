package com.example.aicodereview.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

@Component
@ConfigurationProperties(prefix = "spring.ai.groq")
@Validated
public class GroqProperties {
    @NotBlank(message = "apiKey must be provided for Groq integration")
    private String apiKey;

    // default to empty - callers should check for a non-empty baseUrl if needed
    private String baseUrl = "https://api.groq.ai";

    private String chatModel = "groq-alpha-chat";

    // getters & setters
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getChatModel() { return chatModel; }
    public void setChatModel(String chatModel) { this.chatModel = chatModel; }
}
