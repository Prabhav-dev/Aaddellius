package com.example.prototypeapp.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ImageRequest {

    @NotBlank(message = "Image prompt cannot be empty.")
    @Size(min = 3, max = 500, message = "Image prompt must be between 3 and 500 characters.")
    private String prompt;

    @Min(value = 1, message = "numberOfImages must be at least 1.")
    @Max(value = 4, message = "numberOfImages must be at most 4.")
    private int numberOfImages = 1;

    @NotBlank(message = "size is required.")
    @Pattern(regexp = "^(256x256|512x512|1024x1024)$", message = "size must be one of: 256x256, 512x512, 1024x1024.")
    private String size = "512x512";

    @Pattern(regexp = "^(general|logo|brand_mark|product_hero)$",
            message = "preset must be one of: general, logo, brand_mark, product_hero.")
    private String preset = "general";

    @Pattern(regexp = "^(1:1|16:9|4:3|9:16)$",
            message = "aspectRatio must be one of: 1:1, 16:9, 4:3, 9:16.")
    private String aspectRatio = "1:1";
}
