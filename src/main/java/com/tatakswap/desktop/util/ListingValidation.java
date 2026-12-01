package com.tatakswap.desktop.util;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

public final class ListingValidation {
    private static final Set<String> CATEGORIES = Set.of("Uniforms", "PE gear", "School supplies", "Books");
    private static final Set<String> CONDITIONS = Set.of("Like new", "Good", "Fair");

    private ListingValidation() { }

    public static void validateFields(String title, String category, String size, double price,
                                      String condition, String location, String description) {
        if (title == null || title.trim().length() < 3 || title.trim().length() > 100) {
            throw new IllegalArgumentException("Title must be 3–100 characters.");
        }
        if (!CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Choose a valid listing category.");
        }
        if (size != null && size.length() > 40) {
            throw new IllegalArgumentException("Size must be 40 characters or fewer.");
        }
        if (!Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException("Enter a valid non-negative price.");
        }
        if (!CONDITIONS.contains(condition)) {
            throw new IllegalArgumentException("Choose a valid condition.");
        }
        if (location == null || location.trim().length() < 2 || location.trim().length() > 120) {
            throw new IllegalArgumentException("Meetup location must be 2–120 characters.");
        }
        if (description == null || description.trim().length() < 10 || description.trim().length() > 2000) {
            throw new IllegalArgumentException("Description must be 10–2,000 characters.");
        }
    }

    public static String validatePhoto(Path photo) throws IOException {
        if (photo == null || !Files.isRegularFile(photo)) {
            throw new IllegalArgumentException("Choose a listing photo.");
        }
        if (Files.size(photo) > 5L * 1024 * 1024) {
            throw new IllegalArgumentException("Listing photos must be 5 MB or smaller.");
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(photo.toFile())) {
            if (input == null) return invalidImage();
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) return invalidImage();
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                return switch (reader.getFormatName().toLowerCase(java.util.Locale.ROOT)) {
                    case "jpg", "jpeg" -> "image/jpeg";
                    case "png" -> "image/png";
                    case "webp" -> "image/webp";
                    default -> invalidImage();
                };
            } finally {
                reader.dispose();
            }
        }
    }

    private static String invalidImage() {
        throw new IllegalArgumentException("Use a valid JPG, PNG, or WebP image.");
    }
}
