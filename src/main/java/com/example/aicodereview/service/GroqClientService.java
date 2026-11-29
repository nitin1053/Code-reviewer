package com.example.aicodereview.service;

import com.example.aicodereview.config.GroqProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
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
    public String chatCompletion(List<Map<String, String>> messages, Integer maxCompletionTokens, Double temperature) {
        if (!StringUtils.hasText(groqProperties.getApiKey())) {
            throw new IllegalStateException("Groq is not configured. Set the GROQ_API_KEY environment variable.");
        }
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", groqProperties.getChatModel());
            body.put("messages", messages);
            if (maxCompletionTokens != null) body.put("max_completion_tokens", maxCompletionTokens);
            if (temperature != null) body.put("temperature", temperature);
            body.put("response_format", Map.of("type", "json_object"));

            Mono<String> respMono = webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(30)); // tune as needed

            String resp = respMono.block();

            if (resp == null) throw new IllegalStateException("Groq returned an empty response.");

            JsonNode root = objectMapper.readTree(resp);
            if (root.has("choices") && root.get("choices").isArray() && root.get("choices").size() > 0) {
                JsonNode first = root.get("choices").get(0);
                if (first.has("message") && first.get("message").has("content")) {
                    JsonNode content = first.get("message").get("content");
                    if (content.isTextual()) return content.asText();
                    throw new IllegalStateException("Groq returned content in an unsupported format.");
                }
            }
            throw new IllegalStateException("Groq returned a response without a completion.");
        } catch (WebClientResponseException e) {
            int status = e.getStatusCode().value();
            String message = switch (status) {
                case 401, 403 -> "Groq rejected the API key or account permissions (HTTP " + status + "). Check GROQ_API_KEY and account access.";
                case 404 -> "Groq could not find the configured model or endpoint (HTTP 404). Check GROQ_CHAT_MODEL and GROQ_BASE_URL; the current model is "
                        + groqProperties.getChatModel() + ".";
                case 429 -> "Groq rate limit or usage quota reached (HTTP 429). Check your account limits and try again later.";
                default -> "Groq request failed with HTTP " + status + ". Check the model configuration and Groq service status.";
            };
            throw new IllegalStateException(message, e);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Could not complete the Groq request. Check network connectivity and configuration.", e);
        }
    }
}
