package com.example.prototypeapp.service;

import com.example.prototypeapp.api.ChatResponse;
import com.example.prototypeapp.exception.ChatbotServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ChatbotServiceTest {

    @Test
    void returnsDemoResponseWhenApiKeyIsMissing() {
        ChatbotService service = new ChatbotService(
                RestClient.builder(),
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash",
                ""
        );

        ChatResponse response = service.getChatResponse("Hello Gemini");
        assertThat(response.getBotMessage()).contains("Demo mode").contains("Hello Gemini");
    }

    @Test
    void callsGeminiApiWhenApiKeyIsConfigured() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-secret-key"))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hello from Gemini!\"}]}}]}",
                        MediaType.APPLICATION_JSON
                ));

        ChatbotService service = new ChatbotService(
                builder,
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash",
                "test-secret-key"
        );

        ChatResponse response = service.getChatResponse("Hi");
        assertThat(response.getBotMessage()).isEqualTo("Hello from Gemini!");
        server.verify();
    }

    @Test
    void throwsChatbotServiceExceptionOnUpstreamFailure() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"))
                .andRespond(withServerError());

        ChatbotService service = new ChatbotService(
                builder,
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash",
                "test-secret-key"
        );

        assertThatThrownBy(() -> service.getChatResponse("Hi"))
                .isInstanceOf(ChatbotServiceException.class)
                .hasMessageContaining("Failed to communicate");
    }

    @Test
    void rejectsBlankOrOversizedPrompt() {
        ChatbotService service = new ChatbotService(
                RestClient.builder(),
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash",
                ""
        );

        assertThatThrownBy(() -> service.getChatResponse("   "))
                .isInstanceOf(ChatbotServiceException.class);

        assertThatThrownBy(() -> service.getChatResponse("a".repeat(4001)))
                .isInstanceOf(ChatbotServiceException.class);
    }
}
