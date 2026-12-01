package com.tatakswap.desktop.util;

import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

public final class ImageCache {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(12))
            .build();
    private static final ConcurrentMap<String, CompletableFuture<Image>> CACHE = new ConcurrentHashMap<>();

    private ImageCache() { }

    public static void load(String source, Consumer<Image> onLoaded, Consumer<Exception> onError) {
        load(source, 1600, 1600, onLoaded, onError);
    }

    public static void loadThumbnail(String source, int maxWidth, int maxHeight,
                                     Consumer<Image> onLoaded, Consumer<Exception> onError) {
        load(source, maxWidth, maxHeight, onLoaded, onError);
    }

    private static void load(String source, int maxWidth, int maxHeight,
                             Consumer<Image> onLoaded, Consumer<Exception> onError) {
        String cacheKey = source + "#" + maxWidth + "x" + maxHeight;
        CompletableFuture<Image> image = CACHE.computeIfAbsent(cacheKey,
                key -> CompletableFuture.supplyAsync(() -> decode(source, maxWidth, maxHeight)));
        image.whenComplete((loaded, failure) -> Platform.runLater(() -> {
            if (failure == null) {
                onLoaded.accept(loaded);
            } else {
                CACHE.remove(cacheKey, image);
                Throwable cause = failure.getCause() == null ? failure : failure.getCause();
                onError.accept(cause instanceof Exception exception
                        ? exception
                        : new IllegalStateException("Could not load listing photo.", cause));
            }
        }));
    }

    private static Image decode(String source, int maxWidth, int maxHeight) {
        try {
            byte[] content;
            URI uri = URI.create(source);
            if ("file".equalsIgnoreCase(uri.getScheme())) {
                content = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(uri));
            } else {
                HttpRequest request = HttpRequest.newBuilder(uri)
                        .timeout(Duration.ofSeconds(30))
                        .GET()
                        .build();
                HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
                if (response.statusCode() / 100 != 2) {
                    throw new IllegalStateException("Photo request failed (" + response.statusCode() + ").");
                }
                content = response.body();
            }
            BufferedImage decoded = decodeBounded(content, maxWidth, maxHeight);
            if (decoded == null) {
                throw new IllegalStateException("This image format is not supported.");
            }
            return SwingFXUtils.toFXImage(decoded, null);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not decode listing photo.", exception);
        }
    }

    private static BufferedImage decodeBounded(byte[] content, int maxWidth, int maxHeight) throws Exception {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            if (input == null) return null;
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) return null;
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                int sample = Math.max(1, Math.max(
                        (int) Math.ceil((double) width / maxWidth),
                        (int) Math.ceil((double) height / maxHeight)));
                ImageReadParam parameters = reader.getDefaultReadParam();
                parameters.setSourceSubsampling(sample, sample, 0, 0);
                return reader.read(0, parameters);
            } finally {
                reader.dispose();
            }
        }
    }
}
