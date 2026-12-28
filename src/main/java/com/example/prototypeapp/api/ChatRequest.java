package com.example.prototypeapp.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChatRequest {

    @NotBlank(message = "Prompt cannot be empty.")
    @Size(max = 4000, message = "Prompt must be at most 4000 characters.")
    private String prompt;
}
