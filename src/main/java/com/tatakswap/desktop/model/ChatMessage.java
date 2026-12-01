package com.tatakswap.desktop.model;

public record ChatMessage(String id, String conversationId, String body, String senderId, String createdAt) { }
