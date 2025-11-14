package com.example.aicodereview.service;

import com.example.aicodereview.config.GroqProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GroqClientService {

    private final WebClient webClient;
    private final GroqProperties groqProperties;
    private final ObjectMapper objectMapper;

    public GroqClientService(GroqProperties groqProperties, ObjectMapper objectMapper, WebClient.Builder webClientBuilder) {
        this.groqProperties = groqProperties;
        this.objectMapper = objectMapper;
        this.webClient = webClientBuilder
                .baseUrl(groqProperties.getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + groqProperties.getApiKey())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * Send messages to Groq chat completions and return the textual reply.
     * Returns the raw model text (best-effort extraction).
     */
    public String chatCompletion(String systemPrompt, List<Map<String, String>> messages, Integer maxTokens, Double temperature) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", groqProperties.getChatModel());
            // Groq/OpenAI-compatible input: messages is an array of {role, content}
            body.put("messages", messages);
            if (maxTokens != null) body.put("max_tokens", maxTokens);
            if (temperature != null) body.put("temperature", temperature);

            Mono<String> respMono = webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(30)); // tune as needed

            String resp = respMono.block();

            if (resp == null) return "No response from Groq";

            // best-effort parse for content. Groq aims for OpenAI-compatible response.
            JsonNode root = objectMapper.readTree(resp);
            // Try OpenAI-style path: choices[0].message.content or choices[0].message.content[0].text
            if (root.has("choices") && root.get("choices").isArray() && root.get("choices").size() > 0) {
                JsonNode first = root.get("choices").get(0);
                // try multiple common shapes
                if (first.has("message") && first.get("message").has("content")) {
                    JsonNode content = first.get("message").get("content");
                    if (content.isTextual()) return content.asText();
                    // sometimes content is an object/array
                    return content.toString();
                }
                if (first.has("text")) return first.get("text").asText();
            }

            // fallback to returning entire response
            return resp;
        } catch (Exception e) {
            throw new RuntimeException("Error calling Groq: " + e.getMessage(), e);
        }
    }
}
