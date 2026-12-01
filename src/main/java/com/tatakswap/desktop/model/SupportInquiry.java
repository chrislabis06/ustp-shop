package com.tatakswap.desktop.model;

public record SupportInquiry(String id, String senderName, String email, String subject,
                             String category, String message, String status, String createdAt) { }
