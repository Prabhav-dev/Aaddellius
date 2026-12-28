package com.example.prototypeapp.service;

import com.example.prototypeapp.api.ImageRequest;
import com.example.prototypeapp.api.ImageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ImageGenerationServiceTest {

    @Test
    void fallsBackToDemoModeWhenApiKeyIsMissing() {
        ImageGenerationService service = new ImageGenerationService(
                RestClient.builder(),
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash-image",
                "",
                10,
                60
        );

        ImageRequest request = new ImageRequest();
        request.setPrompt("solar microgrid logo");
        request.setPreset("logo");
        request.setNumberOfImages(1);
        request.setSize("512x512");

        ImageResponse response = service.generateImage(request, "sess-1");
        assertThat(response.isDemoMode()).isTrue();
        assertThat(response.getNotice()).contains("Demo preview");
        assertThat(response.getImageUrls()).hasSize(1);
        assertThat(response.getImageUrls().get(0)).startsWith("data:image/svg+xml");
    }

    @Test
    void callsGeminiImageApiWhenKeyIsConfigured() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"inlineData\":{\"mimeType\":\"image/png\",\"data\":\"iVBORw0KGgo=\"}}]}}]}",
                        MediaType.APPLICATION_JSON
                ));

        ImageGenerationService service = new ImageGenerationService(
                builder,
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash-image",
                "test-key",
                10,
                60
        );

        ImageRequest request = new ImageRequest();
        request.setPrompt("minimalist anvil logo");
        request.setPreset("logo");
        request.setAspectRatio("1:1");
        request.setNumberOfImages(1);
        request.setSize("512x512");

        ImageResponse response = service.generateImage(request, "sess-2");
        assertThat(response.isDemoMode()).isFalse();
        assertThat(response.getImageUrls()).containsExactly("data:image/png;base64,iVBORw0KGgo=");
        server.verify();
    }

    @Test
    void fallsBackToDemoModeOnUpstream429RateLimit() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        ImageGenerationService service = new ImageGenerationService(
                builder,
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash-image",
                "test-key",
                10,
                60
        );

        ImageRequest request = new ImageRequest();
        request.setPrompt("clean brand mark");
        request.setPreset("brand_mark");
        request.setNumberOfImages(1);
        request.setSize("512x512");

        ImageResponse response = service.generateImage(request, "sess-429");
        assertThat(response.isDemoMode()).isTrue();
        assertThat(response.getNotice()).contains("429");
        assertThat(response.getImageUrls()).hasSize(1);
        server.verify();
    }

    @Test
    void fallsBackToDemoModeOnUpstreamServerError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent"))
                .andRespond(withServerError());

        ImageGenerationService service = new ImageGenerationService(
                builder,
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash-image",
                "test-key",
                10,
                60
        );

        ImageRequest request = new ImageRequest();
        request.setPrompt("product hero shot");
        request.setPreset("product_hero");
        request.setNumberOfImages(1);
        request.setSize("512x512");

        ImageResponse response = service.generateImage(request, "sess-500");
        assertThat(response.isDemoMode()).isTrue();
        assertThat(response.getNotice()).contains("unreachable");
        server.verify();
    }

    @Test
    void enforcesPerSessionRateLimitAndFallsBackToDemoMode() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateContent"))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"inlineData\":{\"mimeType\":\"image/png\",\"data\":\"AAAA\"}}]}}]}",
                        MediaType.APPLICATION_JSON
                ));

        ImageGenerationService service = new ImageGenerationService(
                builder,
                "https://generativelanguage.googleapis.com",
                "gemini-2.5-flash-image",
                "test-key",
                1,
                60
        );

        ImageRequest request = new ImageRequest();
        request.setPrompt("startup icon");
        request.setNumberOfImages(1);
        request.setSize("512x512");

        ImageResponse first = service.generateImage(request, "sess-cap");
        assertThat(first.isDemoMode()).isFalse();

        ImageResponse second = service.generateImage(request, "sess-cap");
        assertThat(second.isDemoMode()).isTrue();
        assertThat(second.getNotice()).contains("usage cap");
        server.verify();
    }
}
