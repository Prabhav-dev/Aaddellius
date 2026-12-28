package com.example.prototypeapp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PageAndSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"/", "/chatbot", "/image-generator", "/connection", "/product", "/profile/create", "/video", "/license"})
    void publicPagesLoadSuccessfully(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"));
    }

    @Test
    void chatbotPageDoesNotExposeBrowserApiKeyOrDirectGeminiCall() throws Exception {
        mockMvc.perform(get("/chatbot"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("const apiKey"))))
                .andExpect(content().string(not(containsString("generativelanguage.googleapis.com"))));
    }

    @Test
    void formPostWithoutCsrfIsRejected() throws Exception {
        mockMvc.perform(post("/profile/save")
                        .param("name", "Test User")
                        .param("email", "test@example.com"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unlistedEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/admin/internal"))
                .andExpect(status().isUnauthorized());
    }
}
