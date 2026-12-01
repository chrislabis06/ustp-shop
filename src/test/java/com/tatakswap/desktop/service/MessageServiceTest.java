package com.tatakswap.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tatakswap.desktop.model.ChatMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MessageServiceTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void parsesMessageRowsFromSupabaseJson() throws Exception {
        JsonNode rows = json.readTree("""
                [
                  {
                    "id": 42,
                    "conversation_id": 7,
                    "body": "See you at the library.",
                    "sender_id": "student-1",
                    "created_at": "2026-04-04T10:15:30Z"
                  }
                ]
                """);

        List<ChatMessage> messages = MessageService.parseMessages(rows);

        assertEquals(1, messages.size());
        assertEquals("42", messages.getFirst().id());
        assertEquals("7", messages.getFirst().conversationId());
        assertEquals("See you at the library.", messages.getFirst().body());
        assertEquals("student-1", messages.getFirst().senderId());
    }

    @Test void refreshDetectionUsesLatestMessageIdentityEvenAtHundredRows() {
        List<ChatMessage> before=new java.util.ArrayList<>(),after=new java.util.ArrayList<>();
        for(int i=0;i<100;i++){before.add(new ChatMessage(""+i,"7","body"+i,"u","t"+i));after.add(new ChatMessage(""+i,"7","body"+i,"u","t"+i));}
        assertFalse(MessageService.hasNewMessages(before,after));
        after.set(99,new ChatMessage("100","7","new","u","t100"));
        assertTrue(MessageService.hasNewMessages(before,after));
    }
}
