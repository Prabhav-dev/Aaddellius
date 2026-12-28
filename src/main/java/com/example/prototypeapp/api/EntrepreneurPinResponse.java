package com.example.prototypeapp.api;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EntrepreneurPinResponse {
    private Long id;
    private String name;
    private String startupName;
    private String role;
    private String city;
    private String country;
    private Double latitude;
    private Double longitude;
    private String avatarUrl;
    private String profileUrl;
}
