package com.tatakswap.desktop.util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;

public final class SupabaseClient {
    private final AppConfig config;
    private final HttpClient http;

    public SupabaseClient() {
        this(new AppConfig());
    }

    public SupabaseClient(AppConfig config) {
        this.config = config;
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();
    }

    public String baseUrl() {
        return config.supabaseUrl();
    }

    public String publishableKey() {
        return config.publishableKey();
    }

    public boolean configured() {
        return !baseUrl().isBlank() && !publishableKey().isBlank();
    }

    public HttpResponse<String> request(
            String method, String path, String accessToken, String body, String preference, Duration timeout
    ) throws Exception {
        HttpRequest.Builder request = requestBuilder(path, accessToken, timeout);
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        if (preference != null) {
            request.header("Prefer", preference);
        }
        request.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    public HttpResponse<String> upload(
            String path, Path file, String contentType, String accessToken, Duration timeout
    ) throws Exception {
        HttpRequest request = requestBuilder(path, accessToken, timeout)
                .header("Content-Type", contentType)
                .header("x-upsert", "false")
                .POST(HttpRequest.BodyPublishers.ofFile(file))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder requestBuilder(String path, String accessToken, Duration timeout) {
        if (!configured()) {
            throw new IllegalStateException("Supabase is not configured.");
        }
        String bearer = accessToken == null || accessToken.isBlank() ? publishableKey() : accessToken;
        return HttpRequest.newBuilder(URI.create(baseUrl() + path))
                .timeout(timeout)
                .header("apikey", publishableKey())
                .header("Authorization", "Bearer " + bearer);
    }
}
