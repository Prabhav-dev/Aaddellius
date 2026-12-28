package com.example.prototypeapp.service;

import com.example.prototypeapp.model.UserProfile;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validates and sanitizes entrepreneur profile fields, including coordinates and avatar URLs.
 */
@Service
public class ProfileSanitizer {

    private static final int MAX_AVATAR_LENGTH = 8192;
    private static final Pattern SAFE_DATA_IMAGE_PATTERN =
            Pattern.compile("^data:image/(png|jpeg|jpg|webp|gif);base64,[A-Za-z0-9+/=]+$");

    public void sanitizeAndValidate(UserProfile profile) {
        if (profile == null) {
            throw new IllegalArgumentException("Profile cannot be null.");
        }

        profile.setName(trimToNull(profile.getName()));
        profile.setEmail(trimToNull(profile.getEmail()));
        profile.setBio(trimToNull(profile.getBio()));
        profile.setStartupName(trimToNull(profile.getStartupName()));
        profile.setRole(trimToNull(profile.getRole()));
        profile.setCity(trimToNull(profile.getCity()));
        profile.setCountry(trimToNull(profile.getCountry()));

        validateCoordinates(profile.getLatitude(), profile.getLongitude());
        profile.setAvatarUrl(sanitizeAvatarUrl(profile.getAvatarUrl()));
    }

    public void validateCoordinates(Double latitude, Double longitude) {
        if (latitude == null && longitude == null) {
            return;
        }
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Both latitude and longitude must be provided together.");
        }
        if (Double.isNaN(latitude) || Double.isInfinite(latitude) || latitude < -90.0 || latitude > 90.0) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90.");
        }
        if (Double.isNaN(longitude) || Double.isInfinite(longitude) || longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180.");
        }
    }

    public String sanitizeAvatarUrl(String rawUrl) {
        String trimmed = trimToNull(rawUrl);
        if (trimmed == null) {
            return null;
        }
        if (trimmed.length() > MAX_AVATAR_LENGTH) {
            throw new IllegalArgumentException("Avatar URL or image data exceeds maximum length.");
        }
        if (trimmed.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Avatar URL must not contain whitespace.");
        }

        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("data:")) {
            if (!SAFE_DATA_IMAGE_PATTERN.matcher(trimmed).matches()) {
                throw new IllegalArgumentException(
                        "Uploaded avatar must be a valid base64 PNG, JPEG, WebP, or GIF image."
                );
            }
            return trimmed;
        }

        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            try {
                URI uri = URI.create(trimmed);
                if (uri.getHost() == null || uri.getHost().isBlank()) {
                    throw new IllegalArgumentException("Avatar URL must include a valid host.");
                }
                return trimmed;
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Avatar URL is malformed.");
            }
        }

        throw new IllegalArgumentException("Avatar URL must start with https://, http://, or be a valid image upload.");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
