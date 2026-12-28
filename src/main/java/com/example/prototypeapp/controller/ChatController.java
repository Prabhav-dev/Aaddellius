package com.example.prototypeapp.controller;

import com.example.prototypeapp.api.ChatRequest;
import com.example.prototypeapp.api.ChatResponse;
import com.example.prototypeapp.service.ChatbotService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chatbot")
public class ChatController {

    private final ChatbotService chatbotService;

    @Autowired
    public ChatController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    /**
     * Handles POST requests to /api/chatbot/send.
     * Validates the prompt and delegates to ChatbotService.
     */
    @PostMapping("/send")
    public ChatResponse sendMessage(@Valid @RequestBody ChatRequest request) {
        return chatbotService.getChatResponse(request.getPrompt());
    }
}
