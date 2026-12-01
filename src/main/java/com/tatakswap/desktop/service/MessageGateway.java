package com.tatakswap.desktop.service;

import com.tatakswap.desktop.model.ChatMessage;
import com.tatakswap.desktop.model.Conversation;

import java.util.List;

public interface MessageGateway {
    String startConversation(String listingId, String buyerId, String token) throws Exception;
    List<Conversation> loadConversations(String userId, String token) throws Exception;
    List<ChatMessage> loadMessages(String conversationId, String token) throws Exception;
    ChatMessage sendMessage(String conversationId, String senderId, String body, String token) throws Exception;
}
