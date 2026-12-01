package com.tatakswap.desktop.service;

import com.tatakswap.desktop.model.SupportInquiry;

import java.util.List;

public interface SupportGateway {
    void submit(String userId, String name, String email, String category, String subject,
                String message, String token) throws Exception;
    List<SupportInquiry> loadAll(String token) throws Exception;
    void updateStatus(String id, String status, String token) throws Exception;
}
