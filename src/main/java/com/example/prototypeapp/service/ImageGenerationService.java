package com.example.prototypeapp.service;

import com.example.prototypeapp.api.ImageRequest;
import com.example.prototypeapp.api.ImageResponse;
import com.example.prototypeapp.exception.ImageGenerationFailedException;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class ImageGenerationService {

    private static final int MIN_PROMPT_LENGTH = 3;
    private static final int MAX_PROMPT_LENGTH = 500;
    private static final int MIN_IMAGES = 1;
    private static final int MAX_IMAGES = 4;
    private static final Set<String> ALLOWED_SIZES = Set.of("256x256", "512x512", "1024x1024");

    public ImageResponse generateImage(ImageRequest request) {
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

        List<String> demoUrls = IntStream.range(0, count)
                .mapToObj(i -> buildDemoSvgDataUri(trimmedPrompt, size, i + 1, count))
                .collect(Collectors.toList());

        ImageResponse response = new ImageResponse();
        response.setImageUrls(demoUrls);
        response.setDemoMode(true);
        response.setNotice("Demo preview: generated locally because no external image provider is configured.");
        response.setError(null);
        return response;
    }

    private String buildDemoSvgDataUri(String prompt, String size, int index, int total) {
        String[] dims = size.split("x");
        int width = Integer.parseInt(dims[0]);
        int height = Integer.parseInt(dims[1]);
        String escapedPrompt = HtmlUtils.htmlEscape(
                prompt.length() > 48 ? prompt.substring(0, 45) + "..." : prompt
        );

        String svg = String.format(
                "<svg xmlns='http://www.w3.org/2000/svg' width='%d' height='%d' viewBox='0 0 %d %d'>"
                        + "<defs><linearGradient id='g' x1='0' y1='0' x2='1' y2='1'>"
                        + "<stop offset='0%%' stop-color='#1e293b'/><stop offset='100%%' stop-color='#334155'/>"
                        + "</linearGradient></defs>"
                        + "<rect width='100%%' height='100%%' fill='url(#g)' rx='12'/>"
                        + "<text x='50%%' y='38%%' text-anchor='middle' fill='#38bdf8' font-family='sans-serif' font-size='18' font-weight='bold'>DEMO IMAGE (%d/%d)</text>"
                        + "<text x='50%%' y='52%%' text-anchor='middle' fill='#f8fafc' font-family='sans-serif' font-size='15'>%s</text>"
                        + "<text x='50%%' y='64%%' text-anchor='middle' fill='#94a3b8' font-family='sans-serif' font-size='13'>%s</text>"
                        + "</svg>",
                width, height, width, height, index, total, escapedPrompt, size
        );

        String encoded = URLEncoder.encode(svg, StandardCharsets.UTF_8).replace("+", "%20");
        return "data:image/svg+xml;charset=UTF-8," + encoded;
    }
}
