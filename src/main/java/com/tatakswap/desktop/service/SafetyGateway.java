package com.tatakswap.desktop.service;

import com.tatakswap.desktop.model.SafetyReport;

import java.util.List;
import java.util.Set;

public interface SafetyGateway {
    Set<String> blockedUserIds(String userId, String token) throws Exception;
    Set<String> blockedByCurrentUser(String userId, String token) throws Exception;
    boolean isBlockedEither(String userId, String otherId, String token) throws Exception;
    void setBlocked(String userId, String otherId, boolean blocked, String token) throws Exception;
    void report(String reporterId, String targetType, String targetId, String reason, String details,
                String token) throws Exception;
    List<SafetyReport> loadReports(String token) throws Exception;
    void updateReportStatus(String id, String status, String token) throws Exception;
}
