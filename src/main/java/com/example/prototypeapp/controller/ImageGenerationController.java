package com.example.prototypeapp.controller;

import com.example.prototypeapp.api.ImageRequest;
import com.example.prototypeapp.api.ImageResponse;
import com.example.prototypeapp.service.ImageGenerationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/imagegen")
public class ImageGenerationController {

    private final ImageGenerationService imageGenerationService;

    @Autowired
    public ImageGenerationController(ImageGenerationService imageGenerationService) {
        this.imageGenerationService = imageGenerationService;
    }

    @PostMapping("/generate")
    public ImageResponse generateImage(@Valid @RequestBody ImageRequest request, HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(true);
        return imageGenerationService.generateImage(request, session.getId());
    }
}
