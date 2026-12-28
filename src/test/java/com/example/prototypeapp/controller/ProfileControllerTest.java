package com.example.prototypeapp.controller;

import com.example.prototypeapp.model.UserProfile;
import com.example.prototypeapp.repository.UserProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserProfileRepository repository;

    @Test
    void saveAndViewProfilePersistsToH2() throws Exception {
        long countBefore = repository.count();

        mockMvc.perform(post("/profile/save")
                        .with(csrf())
                        .param("name", "Ada Lovelace")
                        .param("email", "ada@example.com")
                        .param("bio", "Mathematician and writer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/profile/welcome?*"));

        assertThat(repository.count()).isEqualTo(countBefore + 1);
        UserProfile saved = repository.findAll().stream()
                .filter(p -> "ada@example.com".equals(p.getEmail()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(get("/profile/view").param("id", saved.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("profile-view"))
                .andExpect(content().string(containsString("Ada Lovelace")))
                .andExpect(content().string(containsString("ada@example.com")));
    }

    @Test
    void invalidProfileSubmissionReturnsFormWithErrors() throws Exception {
        mockMvc.perform(post("/profile/save")
                        .with(csrf())
                        .param("name", "")
                        .param("email", "not-an-email"))
                .andExpect(status().isOk())
                .andExpect(view().name("profile-form"));
    }

    @Test
    void viewMissingProfileReturns404() throws Exception {
        mockMvc.perform(get("/profile/view").param("id", "999999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }
}
