package com.tatakswap.desktop.model;

public record SafetyReport(String id, String reporterId, String targetType, String targetId,
                           String reason, String details, String status, String createdAt) { }
