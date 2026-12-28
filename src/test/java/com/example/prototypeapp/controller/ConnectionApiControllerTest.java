package com.example.prototypeapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ConnectionApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsAndListsEntrepreneurPin() throws Exception {
        mockMvc.perform(post("/api/connections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Elena Rostova",
                                  "email": "elena@grid.io",
                                  "startupName": "GridPulse",
                                  "role": "Founder",
                                  "city": "Berlin",
                                  "country": "Germany",
                                  "latitude": 52.52,
                                  "longitude": 13.405,
                                  "avatarUrl": "https://example.com/elena.jpg"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Elena Rostova"))
                .andExpect(jsonPath("$.startupName").value("GridPulse"))
                .andExpect(jsonPath("$.latitude").value(52.52));

        mockMvc.perform(get("/api/connections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Elena Rostova")));
    }

    @Test
    void rejectsJavascriptAvatarUrl() throws Exception {
        mockMvc.perform(post("/api/connections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bad Actor",
                                  "email": "bad@example.com",
                                  "latitude": 10.0,
                                  "longitude": 20.0,
                                  "avatarUrl": "javascript:alert(1)"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}
