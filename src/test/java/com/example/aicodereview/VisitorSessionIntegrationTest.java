package com.example.aicodereview;

import com.example.aicodereview.controller.VisitorSessionController;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VisitorSessionIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void websiteCreatesAnonymousSessionWithoutPassword() throws Exception {
        MvcResult initialized = mockMvc.perform(get("/api/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();

        Cookie sessionCookie = initialized.getResponse().getCookie(VisitorSessionController.SESSION_COOKIE);
        assertNotNull(sessionCookie);
        assertTrue(initialized.getResponse().getHeader(HttpHeaders.SET_COOKIE).contains("HttpOnly"));
        assertTrue(initialized.getResponse().getHeader(HttpHeaders.SET_COOKIE).contains("SameSite=Strict"));

        mockMvc.perform(get("/api/session").cookie(sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(post("/api/reviews")
                        .cookie(sessionCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"","language":"Java","focus":"balanced"}
                                """))
                .andExpect(status().isBadRequest());
    }
}
