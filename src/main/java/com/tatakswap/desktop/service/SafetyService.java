package com.tatakswap.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tatakswap.desktop.model.SafetyReport;
import com.tatakswap.desktop.util.SupabaseClient;

import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class SafetyService implements SafetyGateway {
    private final SupabaseClient supabase = new SupabaseClient();
    private final ObjectMapper json = new ObjectMapper();

    public Set<String> blockedUserIds(String userId, String token) throws Exception {
        JsonNode rows = json.readTree(call("POST", "/rest/v1/rpc/list_blocked_user_ids", token, "{}", null));
        Set<String> ids = new LinkedHashSet<>();
        for (JsonNode row : rows) ids.add(row.path("user_id").asText());
        return ids;
    }

    public Set<String> blockedByCurrentUser(String userId, String token) throws Exception {
        JsonNode rows = json.readTree(call("GET", "/rest/v1/user_blocks?select=blocked_id&blocker_id=eq." + encode(userId), token, null, null));
        Set<String> ids = new LinkedHashSet<>();
        for (JsonNode row : rows) ids.add(row.path("blocked_id").asText());
        return ids;
    }

    public boolean isBlockedEither(String userId, String otherId, String token) throws Exception {
        if (userId.equals(otherId)) return false;
        ObjectNode body = json.createObjectNode().put("other_user_id", otherId);
        return json.readTree(call("POST", "/rest/v1/rpc/is_blocked_with", token, json.writeValueAsString(body), null)).asBoolean();
    }

    public void setBlocked(String userId, String otherId, boolean blocked, String token) throws Exception {
        if (userId.equals(otherId)) throw new IllegalArgumentException("You cannot block your own account.");
        String query = "/rest/v1/user_blocks?blocker_id=eq." + encode(userId) + "&blocked_id=eq." + encode(otherId);
        if (blocked) {
            ObjectNode row = json.createObjectNode().put("blocker_id", userId).put("blocked_id", otherId);
            try { call("POST", "/rest/v1/user_blocks", token, json.writeValueAsString(row), "return=minimal"); }
            catch (IllegalStateException error) { if (!error.getMessage().contains("409")) throw error; }
        } else call("DELETE", query, token, null, null);
    }

    public void report(String reporterId, String targetType, String targetId, String reason, String details,
                       String token) throws Exception {
        if (!List.of("listing", "user").contains(targetType)) throw new IllegalArgumentException("Invalid report target.");
        if (!List.of("scam/spam", "prohibited item", "harassment", "misleading listing", "other").contains(reason))
            throw new IllegalArgumentException("Choose a report reason.");
        ObjectNode row = json.createObjectNode().put("reporter_id", reporterId).put("target_type", targetType)
                .put("reason", reason).put("details", details == null ? "" : details.trim());
        if (targetType.equals("listing")) row.put("target_listing_id", Integer.parseInt(targetId));
        else row.put("target_user_id", targetId);
        try { call("POST", "/rest/v1/user_reports", token, json.writeValueAsString(row), "return=minimal"); }
        catch (IllegalStateException error) {
            if (error.getMessage().contains("409")) throw new IllegalStateException("You have already reported this " + targetType + ".");
            throw error;
        }
    }

    public List<SafetyReport> loadReports(String token) throws Exception {
        JsonNode rows = json.readTree(call("GET", "/rest/v1/user_reports?select=id,reporter_id,target_type,target_listing_id,target_user_id,reason,details,status,created_at&order=created_at.desc&limit=500", token, null, null));
        List<SafetyReport> reports = new ArrayList<>();
        for (JsonNode row : rows) {
            String type = row.path("target_type").asText();
            reports.add(new SafetyReport(row.path("id").asText(), row.path("reporter_id").asText(), type,
                    row.path(type.equals("listing") ? "target_listing_id" : "target_user_id").asText(),
                    row.path("reason").asText(), row.path("details").asText(), row.path("status").asText(), row.path("created_at").asText()));
        }
        return reports;
    }

    public void updateReportStatus(String id, String status, String token) throws Exception {
        if (!List.of("open", "reviewed", "resolved").contains(status)) throw new IllegalArgumentException("Choose Open, Reviewed, or Resolved.");
        ObjectNode body = json.createObjectNode().put("status", status);
        call("PATCH", "/rest/v1/user_reports?id=eq." + id, token, json.writeValueAsString(body), "return=minimal");
    }

    private String call(String method, String path, String token, String body, String prefer) throws Exception {
        HttpResponse<String> response = supabase.request(method, path, token, body, prefer, Duration.ofSeconds(20));
        if (response.statusCode() / 100 != 2) throw new IllegalStateException("Safety request failed (" + response.statusCode() + ").");
        return response.body();
    }

    private static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
}
