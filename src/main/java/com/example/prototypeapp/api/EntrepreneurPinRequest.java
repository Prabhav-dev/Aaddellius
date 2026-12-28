package com.example.prototypeapp.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EntrepreneurPinRequest {

    @NotBlank(message = "Name is required.")
    @Size(max = 100, message = "Name must be at most 100 characters.")
    private String name;

    @NotBlank(message = "Email is required.")
    @Email(message = "Please enter a valid email address.")
    @Size(max = 150, message = "Email must be at most 150 characters.")
    private String email;

    @Size(max = 120, message = "Startup name must be at most 120 characters.")
    private String startupName;

    @Size(max = 100, message = "Role must be at most 100 characters.")
    private String role;

    @Size(max = 500, message = "Bio must be at most 500 characters.")
    private String bio;

    @Size(max = 100, message = "City must be at most 100 characters.")
    private String city;

    @Size(max = 100, message = "Country must be at most 100 characters.")
    private String country;

    @NotNull(message = "Latitude is required.")
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90.")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90.")
    private Double latitude;

    @NotNull(message = "Longitude is required.")
    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180.")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180.")
    private Double longitude;

    @Size(max = 8192, message = "Avatar URL or image data is too large.")
    private String avatarUrl;
}
