package com.tatakswap.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tatakswap.desktop.model.ChatMessage;
import com.tatakswap.desktop.model.Conversation;
import com.tatakswap.desktop.util.SupabaseClient;

import java.net.http.HttpResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MessageService implements MessageGateway {
    private final SupabaseClient supabase = new SupabaseClient();
    private final ObjectMapper json = new ObjectMapper();

    public String startConversation(String listingId, String buyerId, String token) throws Exception {
        String query = "/rest/v1/listings?select=owner_id&id=eq." + encode(listingId) + "&status=eq.active";
        JsonNode listings = json.readTree(call("GET", query, token, null, null));
        if (listings.isEmpty()) {
            throw new IllegalStateException("Listing is no longer available.");
        }
        String sellerId = listings.get(0).path("owner_id").asText();
        if (sellerId.isBlank()) {
            throw new IllegalStateException("Messaging is unavailable for this listing because it has no assigned owner.");
        }
        if (sellerId.equals(buyerId)) {
            throw new IllegalStateException("You cannot message yourself about your listing.");
        }

        ObjectNode body = json.createObjectNode()
                .put("listing_id", Integer.parseInt(listingId))
                .put("buyer_id", buyerId)
                .put("seller_id", sellerId);
        try {
            String result = call("POST", "/rest/v1/conversations?select=id", token,
                    json.writeValueAsString(body), "return=representation");
            return json.readTree(result).get(0).path("id").asText();
        } catch (IllegalStateException exception) {
            if (!exception.getMessage().contains("409")) {
                throw exception;
            }
            JsonNode prior = json.readTree(call("GET", "/rest/v1/conversations?select=id&listing_id=eq."
                    + encode(listingId) + "&buyer_id=eq." + encode(buyerId), token, null, null));
            if (prior.isEmpty()) {
                throw exception;
            }
            return prior.get(0).path("id").asText();
        }
    }

    public List<Conversation> loadConversations(String userId, String token) throws Exception {
        String path = "/rest/v1/conversations?select=id,listing_id,buyer_id,seller_id,created_at&or=(buyer_id.eq."
                + encode(userId) + ",seller_id.eq." + encode(userId) + ")&order=created_at.desc";
        JsonNode rows = json.readTree(call("GET", path, token, null, null));
        JsonNode blockedRows=json.readTree(call("POST","/rest/v1/rpc/list_blocked_user_ids",token,"{}",null));
        Set<String> blockedIds=new LinkedHashSet<>();
        for(JsonNode blocked:blockedRows)blockedIds.add(blocked.path("user_id").asText());
        List<JsonNode> visibleRows=new ArrayList<>();
        for(JsonNode row:rows){String peer=row.path("buyer_id").asText().equals(userId)?row.path("seller_id").asText():row.path("buyer_id").asText();if(!blockedIds.contains(peer))visibleRows.add(row);}
        Set<String> otherIds = new LinkedHashSet<>();
        Set<String> listingIds = new LinkedHashSet<>();
        Set<String> conversationIds = new LinkedHashSet<>();
        for (JsonNode row : visibleRows) {
            String otherId = row.path("buyer_id").asText().equals(userId)
                    ? row.path("seller_id").asText()
                    : row.path("buyer_id").asText();
            otherIds.add(otherId);
            listingIds.add(row.path("listing_id").asText());
            conversationIds.add(row.path("id").asText());
        }
        Map<String, String> names = loadValues("profiles", "id", "full_name", otherIds, token);
        Map<String, String> titles = loadValues("listings", "id", "title", listingIds, token);
        Map<String, JsonNode> latestMessages = loadLatestMessages(conversationIds, token);
        List<Conversation> conversations = new ArrayList<>();
        for (JsonNode row : visibleRows) {
            String otherId = row.path("buyer_id").asText().equals(userId)
                    ? row.path("seller_id").asText()
                    : row.path("buyer_id").asText();
            String listingId = row.path("listing_id").asText();
            String id = row.path("id").asText();
            JsonNode latest = latestMessages.get(id);
            conversations.add(new Conversation(row.path("id").asText(), listingId, otherId,
                    names.getOrDefault(otherId, "USTP student"),
                    titles.getOrDefault(listingId, "Campus listing"),
                    row.path("created_at").asText(),
                    latest == null ? "" : latest.path("body").asText(),
                    latest == null ? "" : latest.path("created_at").asText(),
                    latest == null ? "" : latest.path("sender_id").asText(),
                    row.path("seller_id").asText().equals(userId)));
        }
        return conversations;
    }

    private Map<String, String> loadValues(String table, String keyColumn, String valueColumn,
                                           Set<String> ids, String token) throws Exception {
        Map<String, String> values = new LinkedHashMap<>();
        if (ids.isEmpty()) return values;
        String path = "/rest/v1/" + table + "?select=" + keyColumn + "," + valueColumn + "&"
                + keyColumn + "=in.(" + ids.stream().map(MessageService::encode)
                .collect(java.util.stream.Collectors.joining(",")) + ")";
        JsonNode rows = json.readTree(call("GET", path, token, null, null));
        for (JsonNode row : rows) values.put(row.path(keyColumn).asText(), row.path(valueColumn).asText());
        return values;
    }

    private Map<String, JsonNode> loadLatestMessages(Set<String> conversationIds, String token) throws Exception {
        Map<String, JsonNode> latest = new LinkedHashMap<>();
        if (conversationIds.isEmpty()) return latest;
        String path = "/rest/v1/messages?select=conversation_id,body,sender_id,created_at&conversation_id=in.("
                + conversationIds.stream().map(MessageService::encode)
                .collect(java.util.stream.Collectors.joining(",")) + ")&order=created_at.desc&limit=5000";
        JsonNode rows = json.readTree(call("GET", path, token, null, null));
        for (JsonNode row : rows) latest.putIfAbsent(row.path("conversation_id").asText(), row);
        return latest;
    }

    public List<ChatMessage> loadMessages(String conversationId, String token) throws Exception {
        String path = "/rest/v1/messages?select=id,conversation_id,body,sender_id,created_at&conversation_id=eq."
                + encode(conversationId) + "&order=created_at.desc&limit=100";
        JsonNode rows = json.readTree(call("GET", path, token, null, null));
        List<ChatMessage> latest = parseMessages(rows);
        java.util.Collections.reverse(latest);
        return latest;
    }

    public static boolean hasNewMessages(List<ChatMessage> previous,List<ChatMessage> current){
        if(current.isEmpty())return !previous.isEmpty();
        if(previous.isEmpty())return true;
        ChatMessage oldLast=previous.get(previous.size()-1), newLast=current.get(current.size()-1);
        return !oldLast.id().equals(newLast.id()) || !oldLast.createdAt().equals(newLast.createdAt())
                || !oldLast.body().equals(newLast.body()) || current.size()!=previous.size();
    }

    static List<ChatMessage> parseMessages(JsonNode rows) {
        List<ChatMessage> messages = new ArrayList<>();
        for (JsonNode row : rows) {
            messages.add(new ChatMessage(row.path("id").asText(), row.path("conversation_id").asText(),
                    row.path("body").asText(), row.path("sender_id").asText(), row.path("created_at").asText()));
        }
        return messages;
    }

    public ChatMessage sendMessage(String conversationId, String senderId, String body, String token) throws Exception {
        ObjectNode row = json.createObjectNode()
                .put("conversation_id", Integer.parseInt(conversationId))
                .put("sender_id", senderId)
                .put("body", body.trim());
        String result = call("POST", "/rest/v1/messages?select=id,conversation_id,body,sender_id,created_at",
                token, json.writeValueAsString(row), "return=representation");
        JsonNode message = json.readTree(result).get(0);
        return new ChatMessage(message.path("id").asText(), message.path("conversation_id").asText(),
                message.path("body").asText(), message.path("sender_id").asText(),
                message.path("created_at").asText());
    }

    private String call(String method, String path, String token, String body, String preference) throws Exception {
        HttpResponse<String> response = supabase.request(method, path, token, body, preference, Duration.ofSeconds(20));
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("Supabase request failed (" + response.statusCode() + "): "
                    + response.body());
        }
        return response.body();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
