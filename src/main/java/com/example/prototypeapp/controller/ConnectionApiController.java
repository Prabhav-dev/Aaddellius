package com.example.prototypeapp.controller;

import com.example.prototypeapp.api.EntrepreneurPinRequest;
import com.example.prototypeapp.api.EntrepreneurPinResponse;
import com.example.prototypeapp.model.UserProfile;
import com.example.prototypeapp.repository.UserProfileRepository;
import com.example.prototypeapp.service.ProfileSanitizer;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/connections")
public class ConnectionApiController {

    private final UserProfileRepository repository;
    private final ProfileSanitizer sanitizer;

    @Autowired
    public ConnectionApiController(UserProfileRepository repository, ProfileSanitizer sanitizer) {
        this.repository = repository;
        this.sanitizer = sanitizer;
    }

    @GetMapping
    public List<EntrepreneurPinResponse> listMappedEntrepreneurs() {
        return repository.findByLatitudeIsNotNullAndLongitudeIsNotNull().stream()
                .map(this::toPinResponse)
                .toList();
    }

    @PostMapping
    public ResponseEntity<EntrepreneurPinResponse> createPin(@Valid @RequestBody EntrepreneurPinRequest request) {
        UserProfile profile = new UserProfile();
        profile.setName(request.getName());
        profile.setEmail(request.getEmail());
        profile.setStartupName(request.getStartupName());
        profile.setRole(request.getRole());
        profile.setBio(request.getBio());
        profile.setCity(request.getCity());
        profile.setCountry(request.getCountry());
        profile.setLatitude(request.getLatitude());
        profile.setLongitude(request.getLongitude());
        profile.setAvatarUrl(request.getAvatarUrl());

        sanitizer.sanitizeAndValidate(profile);
        UserProfile saved = repository.save(profile);
        return ResponseEntity.status(HttpStatus.CREATED).body(toPinResponse(saved));
    }

    private EntrepreneurPinResponse toPinResponse(UserProfile profile) {
        return EntrepreneurPinResponse.builder()
                .id(profile.getId())
                .name(profile.getName())
                .startupName(profile.getStartupName())
                .role(profile.getRole())
                .city(profile.getCity())
                .country(profile.getCountry())
                .latitude(profile.getLatitude())
                .longitude(profile.getLongitude())
                .avatarUrl(profile.getAvatarUrl())
                .profileUrl("/profile/view?id=" + profile.getId())
                .build();
    }
}
