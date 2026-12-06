package com.smartcrop.chat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls the Google Gemini API: embeddings for search and text generation for answers. */
@Component
public class GeminiClient {

    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final int BATCH = 50;
    private static final int TRIES = 3;

    private final RestClient http;
    private final String apiKey;
    private final String chatModel;
    private final String embedModel;
    private final int dims;

    public GeminiClient(@Value("${app.ai.gemini-api-key:}") String apiKey,
                        @Value("${app.ai.chat-model}") String chatModel,
                        @Value("${app.ai.embed-model}") String embedModel,
                        @Value("${app.ai.embed-dims}") int dims) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.http = RestClient.builder().requestFactory(factory).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.chatModel = chatModel;
        this.embedModel = embedModel;
        this.dims = dims;
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !apiKey.equals("CHANGE_ME");
    }

    public String chatModel() {
        return chatModel;
    }

    public String embedModel() {
        return embedModel;
    }

    /** taskType is RETRIEVAL_DOCUMENT for knowledge entries and RETRIEVAL_QUERY for questions. */
    public List<float[]> embed(List<String> texts, String taskType) {
        List<float[]> out = new ArrayList<>();
        for (int i = 0; i < texts.size(); i += BATCH) {
            List<String> part = texts.subList(i, Math.min(texts.size(), i + BATCH));
            EmbedBatchRequest body = new EmbedBatchRequest(part.stream()
                    .map(t -> new EmbedRequest("models/" + embedModel, new Content(null, List.of(new Part(t, null))),
                            taskType, dims))
                    .toList());
            EmbedBatchResponse res = withRetry(() -> http.post()
                    .uri(BASE + embedModel + ":batchEmbedContents")
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(EmbedBatchResponse.class));
            if (res == null || res.embeddings() == null || res.embeddings().size() != part.size()) {
                throw new IllegalStateException("Gemini returned the wrong number of embeddings");
            }
            for (Values v : res.embeddings()) {
                float[] arr = new float[v.values().size()];
                for (int k = 0; k < arr.length; k++) {
                    arr[k] = v.values().get(k);
                }
                out.add(arr);
            }
        }
        return out;
    }

    public String generate(String systemText, String userText) {
        GenerateRequest body = new GenerateRequest(
                new Content(null, List.of(new Part(systemText, null))),
                List.of(new Content("user", List.of(new Part(userText, null)))),
                new GenerationConfig(0.2, 2048));
        GenerateResponse res = withRetry(() -> http.post()
                .uri(BASE + chatModel + ":generateContent")
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(GenerateResponse.class));
        if (res == null || res.candidates() == null || res.candidates().isEmpty()) {
            return "";
        }
        Content content = res.candidates().get(0).content();
        if (content == null || content.parts() == null) {
            return "";
        }
        return content.parts().stream()
                .filter(p -> !Boolean.TRUE.equals(p.thought()))
                .map(Part::text)
                .filter(Objects::nonNull)
                .collect(Collectors.joining());
    }

    private <T> T withRetry(Supplier<T> call) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= TRIES; attempt++) {
            try {
                return call.get();
            } catch (RuntimeException e) {
                last = e;
                try {
                    Thread.sleep(3000L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        throw new IllegalStateException("Gemini request failed: " + last.getClass().getSimpleName() + ": "
                + last.getMessage());
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Part(String text, Boolean thought) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Content(String role, List<Part> parts) {
    }

    public record EmbedRequest(String model, Content content, String taskType, int outputDimensionality) {
    }

    public record EmbedBatchRequest(List<EmbedRequest> requests) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Values(List<Float> values) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmbedBatchResponse(List<Values> embeddings) {
    }

    public record GenerationConfig(double temperature, int maxOutputTokens) {
    }

    public record GenerateRequest(Content systemInstruction, List<Content> contents, GenerationConfig generationConfig) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Candidate(Content content, String finishReason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GenerateResponse(List<Candidate> candidates) {
    }
}
