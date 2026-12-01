package com.tatakswap.desktop.model;

public record Listing(String id, String title, String category, String size, double price,
                      String condition, String seller, String location, String posted,
                      String description, String status, String imageUrl, String ownerId, String expiresAt) {
    public Listing(String id, String title, String category, String size, double price,
                   String condition, String seller, String location, String posted,
                   String description, String status, String imageUrl, String ownerId) {
        this(id, title, category, size, price, condition, seller, location, posted,
                description, status, imageUrl, ownerId, "");
    }
}
