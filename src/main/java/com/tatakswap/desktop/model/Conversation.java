package com.tatakswap.desktop.model;

public record Conversation(String id, String listingId, String otherUserId, String otherName,
                           String listingTitle, String createdAt, String lastMessage,
                           String lastMessageAt, String lastMessageSenderId,
                           boolean currentUserIsSeller) { }
