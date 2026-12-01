package com.tatakswap.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tatakswap.desktop.model.SupportInquiry;
import com.tatakswap.desktop.util.SupabaseClient;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class SupportService implements SupportGateway {
    private final SupabaseClient supabase = new SupabaseClient();
    private final ObjectMapper json = new ObjectMapper();

    public void submit(String userId, String name, String email, String category, String subject,
                       String message, String token) throws Exception {
        ObjectNode row = json.createObjectNode()
                .put("sender_name", name.trim()).put("sender_email", email.trim())
                .put("category", category).put("subject", subject.trim()).put("message", message.trim());
        if (userId != null && !userId.isBlank()) row.put("user_id", userId);
        call("POST", "/rest/v1/contact_messages", token, json.writeValueAsString(row), "return=minimal");
    }

    public List<SupportInquiry> loadAll(String token) throws Exception {
        JsonNode rows = json.readTree(call("GET", "/rest/v1/contact_messages?select=id,user_id,sender_name,sender_email,category,subject,message,status,created_at&order=created_at.desc&limit=500", token, null, null));
        List<SupportInquiry> result = new ArrayList<>();
        for (JsonNode row : rows) result.add(new SupportInquiry(row.path("id").asText(), row.path("sender_name").asText(),
                row.path("sender_email").asText(), row.path("subject").asText(), row.path("category").asText(),
                row.path("message").asText(), row.path("status").asText(), row.path("created_at").asText()));
        return result;
    }

    public void updateStatus(String id, String status, String token) throws Exception {
        if (!List.of("open", "reviewed", "resolved").contains(status)) throw new IllegalArgumentException("Choose Open, Reviewed, or Resolved.");
        ObjectNode body = json.createObjectNode().put("status", status);
        call("PATCH", "/rest/v1/contact_messages?id=eq." + id, token, json.writeValueAsString(body), "return=minimal");
    }

    private String call(String method, String path, String token, String body, String prefer) throws Exception {
        HttpResponse<String> response = supabase.request(method, path, token, body, prefer, Duration.ofSeconds(20));
        if (response.statusCode() / 100 != 2) throw new IllegalStateException("Support request failed (" + response.statusCode() + ").");
        return response.body();
    }
}
