package com.example.prototypeapp.controller;

import com.example.prototypeapp.api.ChatResponse;
import com.example.prototypeapp.exception.ChatbotServiceException;
import com.example.prototypeapp.service.ChatbotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @SpyBean
    private ChatbotService chatbotService;

    @Test
    void sendMessageReturnsBotReply() throws Exception {
        ChatResponse mockReply = new ChatResponse();
        mockReply.setBotMessage("Mocked reply");
        doReturn(mockReply).when(chatbotService).getChatResponse("Hello");

        mockMvc.perform(post("/api/chatbot/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.botMessage").value("Mocked reply"));
    }

    @Test
    void sendMessageRejectsBlankPrompt() throws Exception {
        mockMvc.perform(post("/api/chatbot/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void sendMessageRejectsOversizedPrompt() throws Exception {
        String huge = "x".repeat(4001);
        mockMvc.perform(post("/api/chatbot/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"" + huge + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void sendMessageReturnsErrorJsonWhenServiceFails() throws Exception {
        doThrow(new ChatbotServiceException("Gemini API unavailable"))
                .when(chatbotService).getChatResponse("trigger-fail");

        mockMvc.perform(post("/api/chatbot/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"trigger-fail\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Gemini API unavailable"));
    }
}
