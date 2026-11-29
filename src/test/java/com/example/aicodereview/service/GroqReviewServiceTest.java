package com.example.aicodereview.service;

import com.example.aicodereview.config.GroqProperties;
import com.example.aicodereview.domain.ReviewRequest;
import com.example.aicodereview.domain.ReviewResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GroqReviewServiceTest {
    private final GroqClientService client = mock(GroqClientService.class);
    private final GroqProperties properties = new GroqProperties();
    private final GroqReviewService service = new GroqReviewService(client, properties, new ObjectMapper());

    @Test
    void parsesStructuredFindings() {
        when(client.chatCompletion(anyList(), any(), any())).thenReturn("""
                {"summary":"One issue found.","findings":[{"severity":"high","category":"bug","title":"Unsafe null access","description":"The value can be null.","line":8,"suggestion":"Check for null.","code":""}]}
                """);

        ReviewResponse response = service.review(new ReviewRequest("return value;", "Java", "balanced"));

        assertEquals("One issue found.", response.summary());
        assertEquals(1, response.findings().size());
        assertEquals(8, response.findings().get(0).line());
        assertEquals(properties.getChatModel(), response.model());
    }

    @Test
    void rejectsMalformedModelOutput() {
        when(client.chatCompletion(anyList(), any(), any())).thenReturn("not JSON");

        assertThrows(IllegalStateException.class,
                () -> service.review(new ReviewRequest("return value;", "Java", "balanced")));
    }

    @Test
    void rejectsIncompleteModelOutput() {
        when(client.chatCompletion(anyList(), any(), any())).thenReturn("""
                {"summary":"No finding list"}
                """);

        assertThrows(IllegalStateException.class,
                () -> service.review(new ReviewRequest("return value;", "Java", "balanced")));
    }

    @Test
    void rejectsOversizedInputBeforeCallingGroq() {
        assertThrows(IllegalArgumentException.class,
                () -> service.review(new ReviewRequest("x".repeat(40001), "Java", "balanced")));
        verifyNoInteractions(client);
    }
}
