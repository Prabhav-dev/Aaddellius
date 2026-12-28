package com.example.prototypeapp.api;

import lombok.Data;

import java.util.List;

@Data
public class ImageResponse {
    private List<String> imageUrls;
    private String error;
    private boolean demoMode;
    private String notice;
}
