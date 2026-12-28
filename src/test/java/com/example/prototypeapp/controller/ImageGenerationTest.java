package com.example.prototypeapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ImageGenerationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void generatesLabeledDemoImagesForValidInput() throws Exception {
        mockMvc.perform(post("/api/imagegen/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"a cat in space\",\"numberOfImages\":2,\"size\":\"512x512\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demoMode").value(true))
                .andExpect(jsonPath("$.notice").isNotEmpty())
                .andExpect(jsonPath("$.imageUrls", hasSize(2)))
                .andExpect(jsonPath("$.imageUrls[0]", startsWith("data:image/svg+xml")));
    }

    @Test
    void rejectsTooShortPrompt() throws Exception {
        mockMvc.perform(post("/api/imagegen/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"hi\",\"numberOfImages\":1,\"size\":\"512x512\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsTooLongPrompt() throws Exception {
        String longPrompt = "a".repeat(501);
        mockMvc.perform(post("/api/imagegen/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"" + longPrompt + "\",\"numberOfImages\":1,\"size\":\"512x512\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsOutOfRangeNumberOfImages() throws Exception {
        mockMvc.perform(post("/api/imagegen/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"mountain sunset\",\"numberOfImages\":5,\"size\":\"512x512\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/imagegen/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"mountain sunset\",\"numberOfImages\":0,\"size\":\"512x512\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsUnsupportedImageSize() throws Exception {
        mockMvc.perform(post("/api/imagegen/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"mountain sunset\",\"numberOfImages\":1,\"size\":\"800x600\"}"))
                .andExpect(status().isBadRequest());
    }
}
