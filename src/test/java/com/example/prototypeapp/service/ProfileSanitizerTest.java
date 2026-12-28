package com.example.prototypeapp.service;

import com.example.prototypeapp.model.UserProfile;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProfileSanitizerTest {

    private final ProfileSanitizer sanitizer = new ProfileSanitizer();

    @Test
    void acceptsValidProfileWithCoordinatesAndHttpsAvatar() {
        UserProfile profile = new UserProfile();
        profile.setName("  Maya Lin  ");
        profile.setEmail("  maya@startup.io  ");
        profile.setCity("  Austin ");
        profile.setLatitude(30.2672);
        profile.setLongitude(-97.7431);
        profile.setAvatarUrl("  https://example.com/avatar.png  ");

        sanitizer.sanitizeAndValidate(profile);

        assertThat(profile.getName()).isEqualTo("Maya Lin");
        assertThat(profile.getCity()).isEqualTo("Austin");
        assertThat(profile.getAvatarUrl()).isEqualTo("https://example.com/avatar.png");
    }

    @Test
    void rejectsUnsafeAvatarUrls() {
        assertThatThrownBy(() -> sanitizer.sanitizeAvatarUrl("javascript:alert(1)"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> sanitizer.sanitizeAvatarUrl("data:image/svg+xml;base64,PHN2Zz4="))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsInvalidOrPartialCoordinates() {
        assertThatThrownBy(() -> sanitizer.validateCoordinates(95.0, 10.0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Latitude");

        assertThatThrownBy(() -> sanitizer.validateCoordinates(10.0, 190.0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Longitude");

        assertThatThrownBy(() -> sanitizer.validateCoordinates(10.0, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("together");
    }
}
