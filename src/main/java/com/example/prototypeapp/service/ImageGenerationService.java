package com.example.prototypeapp.service;

import com.example.prototypeapp.api.ImageRequest;
import com.example.prototypeapp.api.ImageResponse;
import com.example.prototypeapp.exception.ImageGenerationFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class ImageGenerationService {

    private static final Logger log = LoggerFactory.getLogger(ImageGenerationService.class);

    private static final int MIN_PROMPT_LENGTH = 3;
    private static final int MAX_PROMPT_LENGTH = 500;
    private static final int MIN_IMAGES = 1;
    private static final int MAX_IMAGES = 4;
    private static final Set<String> ALLOWED_SIZES = Set.of("256x256", "512x512", "1024x1024");
    private static final Set<String> ALLOWED_ASPECT_RATIOS = Set.of("1:1", "16:9", "4:3", "9:16");
    private static final Map<String, String> PRESET_TEMPLATES = Map.of(
            "general", "%s",
            "logo", "Minimalist vector startup logo design, clean geometry, crisp edges, high contrast on dark neutral background: %s",
            "brand_mark", "Modern iconic brand mark emblem, flat metallic finish, scalable app icon style, centered composition: %s",
            "product_hero", "Studio-lit minimalist product hero visual, sleek industrial design, clean composition, high contrast: %s"
    );

    private final RestClient restClient;
    private final String imageModel;
    private final String apiKey;
    private final int maxRequestsPerWindow;
    private final long windowMillis;
    private final ConcurrentHashMap<String, UsageWindow> sessionUsage = new ConcurrentHashMap<>();

    @Autowired
    public ImageGenerationService(
            RestClient.Builder restClientBuilder,
            @Value("${ai.gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
            @Value("${ai.gemini.image-model:gemini-2.5-flash-image}") String imageModel,
            @Value("${ai.service.key:}") String apiKey,
            @Value("${ai.image.rate-limit.max-requests:10}") int maxRequestsPerWindow,
            @Value("${ai.image.rate-limit.window-minutes:60}") long windowMinutes) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.imageModel = imageModel;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.maxRequestsPerWindow = Math.max(1, maxRequestsPerWindow);
        this.windowMillis = Math.max(1L, windowMinutes) * 60_000L;
    }

    public ImageResponse generateImage(ImageRequest request) {
        return generateImage(request, "default-session");
    }

    public ImageResponse generateImage(ImageRequest request, String sessionKey) {
        if (request == null || request.getPrompt() == null || request.getPrompt().trim().isEmpty()) {
            throw new ImageGenerationFailedException("Image prompt cannot be empty.");
        }

        String trimmedPrompt = request.getPrompt().trim();
        if (trimmedPrompt.length() < MIN_PROMPT_LENGTH || trimmedPrompt.length() > MAX_PROMPT_LENGTH) {
            throw new ImageGenerationFailedException(
                    "Image prompt must be between " + MIN_PROMPT_LENGTH + " and " + MAX_PROMPT_LENGTH + " characters."
            );
        }

        int count = request.getNumberOfImages();
        if (count < MIN_IMAGES || count > MAX_IMAGES) {
            throw new ImageGenerationFailedException(
                    "numberOfImages must be between " + MIN_IMAGES + " and " + MAX_IMAGES + "."
            );
        }

        String size = request.getSize();
        if (size == null || !ALLOWED_SIZES.contains(size)) {
            throw new ImageGenerationFailedException(
                    "Invalid size. Allowed values: 256x256, 512x512, 1024x1024."
            );
        }

        String preset = normalizePreset(request.getPreset());
        String aspectRatio = normalizeAspectRatio(request.getAspectRatio());
        String styledPrompt = applyPresetTemplate(preset, trimmedPrompt);

        if (apiKey.isEmpty()) {
            return buildDemoResponse(
                    trimmedPrompt,
                    size,
                    count,
                    preset,
                    "Demo preview: generated locally because AI_SERVICE_API_KEY is not configured."
            );
        }

        String effectiveSession = (sessionKey == null || sessionKey.isBlank()) ? "default-session" : sessionKey;
        if (!tryConsumeQuota(effectiveSession)) {
            return buildDemoResponse(
                    trimmedPrompt,
                    size,
                    count,
                    preset,
                    "Demo preview: session usage cap reached to protect free-tier API quota."
            );
        }

        try {
            List<String> generatedUrls = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                String dataUri = callGeminiImageApi(styledPrompt, aspectRatio);
                if (dataUri != null) {
                    generatedUrls.add(dataUri);
                }
            }
            if (generatedUrls.isEmpty()) {
                return buildDemoResponse(
                        trimmedPrompt,
                        size,
                        count,
                        preset,
                        "Demo preview: Gemini returned no image data; showing local fallback."
                );
            }

            ImageResponse response = new ImageResponse();
            response.setImageUrls(generatedUrls);
            response.setDemoMode(false);
            response.setNotice("Generated with Gemini (" + imageModel + ") · Preset: " + preset + " (" + aspectRatio + ").");
            response.setError(null);
            return response;
        } catch (HttpClientErrorException.TooManyRequests ex) {
            log.warn("Gemini image API returned HTTP 429 rate limit; falling back to Demo Mode.");
            return buildDemoResponse(
                    trimmedPrompt,
                    size,
                    count,
                    preset,
                    "Demo preview: Gemini free-tier rate limit (429) reached; showing local fallback."
            );
        } catch (RestClientException ex) {
            log.warn("Gemini image API unreachable ({}); falling back to Demo Mode.", ex.getClass().getSimpleName());
            return buildDemoResponse(
                    trimmedPrompt,
                    size,
                    count,
                    preset,
                    "Demo preview: Gemini image service is temporarily unreachable; showing local fallback."
            );
        }
    }

    public boolean tryConsumeQuota(String sessionKey) {
        long now = Instant.now().toEpochMilli();
        UsageWindow updated = sessionUsage.compute(sessionKey, (key, existing) -> {
            if (existing == null || now - existing.windowStartMs >= windowMillis) {
                return new UsageWindow(now, 1);
            }
            return new UsageWindow(existing.windowStartMs, existing.count + 1);
        });
        return updated.count <= maxRequestsPerWindow;
    }

    @SuppressWarnings("unchecked")
    private String callGeminiImageApi(String prompt, String aspectRatio) {
        Map<String, Object> payload = Map.of(
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", prompt))
                        )
                ),
                "generationConfig", Map.of(
                        "responseModalities", List.of("IMAGE"),
                        "imageConfig", Map.of("aspectRatio", aspectRatio)
                )
        );

        Map<String, Object> body = restClient.post()
                .uri("/v1beta/models/{model}:generateContent", imageModel)
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-goog-api-key", apiKey)
                .body(payload)
                .retrieve()
                .body(Map.class);

        return extractInlineImageDataUri(body);
    }

    private String extractInlineImageDataUri(Map<String, Object> body) {
        if (body == null) {
            return null;
        }
        Object candidatesObj = body.get("candidates");
        if (!(candidatesObj instanceof List<?> candidates) || candidates.isEmpty()) {
            return null;
        }
        Object firstCandidate = candidates.get(0);
        if (!(firstCandidate instanceof Map<?, ?> candidateMap)) {
            return null;
        }
        Object contentObj = candidateMap.get("content");
        if (!(contentObj instanceof Map<?, ?> contentMap)) {
            return null;
        }
        Object partsObj = contentMap.get("parts");
        if (!(partsObj instanceof List<?> parts)) {
            return null;
        }
        for (Object partObj : parts) {
            if (!(partObj instanceof Map<?, ?> partMap)) {
                continue;
            }
            Object inlineObj = partMap.get("inlineData");
            if (inlineObj instanceof Map<?, ?> inlineMap) {
                Object dataObj = inlineMap.get("data");
                Object mimeObj = inlineMap.get("mimeType");
                if (dataObj instanceof String data && !data.isBlank()) {
                    String mimeType = (mimeObj instanceof String m && !m.isBlank()) ? m : "image/png";
                    return "data:" + mimeType + ";base64," + data;
                }
            }
        }
        return null;
    }

    private String normalizePreset(String preset) {
        if (preset == null || preset.isBlank()) {
            return "general";
        }
        String normalized = preset.trim();
        if (!PRESET_TEMPLATES.containsKey(normalized)) {
            throw new ImageGenerationFailedException(
                    "Invalid preset. Allowed values: general, logo, brand_mark, product_hero."
            );
        }
        return normalized;
    }

    private String normalizeAspectRatio(String aspectRatio) {
        if (aspectRatio == null || aspectRatio.isBlank()) {
            return "1:1";
        }
        String normalized = aspectRatio.trim();
        if (!ALLOWED_ASPECT_RATIOS.contains(normalized)) {
            throw new ImageGenerationFailedException(
                    "Invalid aspectRatio. Allowed values: 1:1, 16:9, 4:3, 9:16."
            );
        }
        return normalized;
    }

    private String applyPresetTemplate(String preset, String prompt) {
        String template = PRESET_TEMPLATES.getOrDefault(preset, "%s");
        return String.format(template, prompt);
    }

    private ImageResponse buildDemoResponse(String prompt, String size, int count, String preset, String notice) {
        List<String> demoUrls = IntStream.range(0, count)
                .mapToObj(i -> buildDemoSvgDataUri(prompt, size, preset, i + 1, count))
                .collect(Collectors.toList());

        ImageResponse response = new ImageResponse();
        response.setImageUrls(demoUrls);
        response.setDemoMode(true);
        response.setNotice(notice);
        response.setError(null);
        return response;
    }

    private String buildDemoSvgDataUri(String prompt, String size, String preset, int index, int total) {
        String[] dims = size.split("x");
        int width = Integer.parseInt(dims[0]);
        int height = Integer.parseInt(dims[1]);
        String escapedPrompt = HtmlUtils.htmlEscape(
                prompt.length() > 48 ? prompt.substring(0, 45) + "..." : prompt
        );
        String escapedPreset = HtmlUtils.htmlEscape(preset.toUpperCase());

        String svg = String.format(
                "<svg xmlns='http://www.w3.org/2000/svg' width='%d' height='%d' viewBox='0 0 %d %d'>"
                        + "<defs><linearGradient id='g' x1='0' y1='0' x2='1' y2='1'>"
                        + "<stop offset='0%%' stop-color='#0f172a'/><stop offset='100%%' stop-color='#1e293b'/>"
                        + "</linearGradient></defs>"
                        + "<rect width='100%%' height='100%%' fill='url(#g)' rx='12'/>"
                        + "<text x='50%%' y='34%%' text-anchor='middle' fill='#38bdf8' font-family='sans-serif' font-size='18' font-weight='bold'>DEMO IMAGE (%d/%d)</text>"
                        + "<text x='50%%' y='48%%' text-anchor='middle' fill='#f8fafc' font-family='sans-serif' font-size='15'>%s</text>"
                        + "<text x='50%%' y='62%%' text-anchor='middle' fill='#94a3b8' font-family='sans-serif' font-size='13'>%s · %s</text>"
                        + "</svg>",
                width, height, width, height, index, total, escapedPrompt, escapedPreset, size
        );

        String encoded = URLEncoder.encode(svg, StandardCharsets.UTF_8).replace("+", "%20");
        return "data:image/svg+xml;charset=UTF-8," + encoded;
    }

    private record UsageWindow(long windowStartMs, int count) {
    }
}
