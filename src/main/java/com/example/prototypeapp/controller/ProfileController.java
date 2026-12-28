package com.example.prototypeapp.controller;

import com.example.prototypeapp.exception.ResourceNotFoundException;
import com.example.prototypeapp.model.UserProfile;
import com.example.prototypeapp.repository.UserProfileRepository;
import com.example.prototypeapp.service.ProfileSanitizer;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
public class ProfileController {

    @Autowired
    private UserProfileRepository repository;

    @Autowired
    private ProfileSanitizer sanitizer;

    /**
     * GET /profile/create
     * Displays the empty form to the user.
     */
    @GetMapping("/profile/create")
    public String showCreateForm(Model model) {
        model.addAttribute("profile", new UserProfile());
        return "profile-form";
    }

    /**
     * POST /profile/save
     * Validates and saves the submitted profile, then redirects to the welcome page.
     */
    @PostMapping("/profile/save")
    public String saveProfile(@Valid @ModelAttribute("profile") UserProfile profile, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "profile-form";
        }

        try {
            sanitizer.sanitizeAndValidate(profile);
        } catch (IllegalArgumentException ex) {
            bindingResult.reject("profile.invalid", ex.getMessage());
            return "profile-form";
        }

        UserProfile savedProfile = repository.save(profile);

        String redirectUrl = UriComponentsBuilder.fromPath("/profile/welcome")
                .queryParam("name", savedProfile.getName())
                .queryParam("id", savedProfile.getId())
                .build()
                .encode()
                .toUriString();

        return "redirect:" + redirectUrl;
    }

    /**
     * GET /profile/welcome
     * Handles the redirect from /profile/save and renders the welcome page.
     */
    @GetMapping("/profile/welcome")
    public String welcomePage(@RequestParam(required = false) String name,
                              @RequestParam(required = false) Long id,
                              Model model) {
        model.addAttribute("name", name);
        model.addAttribute("profileId", id);
        return "profile-welcome";
    }

    /**
     * GET /profile/view?id={id}
     * Retrieves and displays a saved profile.
     */
    @GetMapping("/profile/view")
    public String viewProfile(@RequestParam Long id, Model model) {
        UserProfile profile = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found with ID: " + id));

        model.addAttribute("profile", profile);
        return "profile-view";
    }
}
