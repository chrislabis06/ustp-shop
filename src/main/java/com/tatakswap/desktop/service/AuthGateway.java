package com.tatakswap.desktop.service;

public interface AuthGateway {
    boolean configured();
    String projectUrl();
    String publishableKey();
    String accessToken();
    String sessionToken() throws Exception;
    String userId();
    String email();
    boolean signedIn();
    String signIn(String identifier, String password) throws Exception;
    String signUp(String email, String password, String fullName) throws Exception;
    String sendRecoveryEmail(String email) throws Exception;
    String resendOtp(String email, String type) throws Exception;
    String verifyEmailOtp(String email, String token, String type) throws Exception;
    String setPassword(String newPassword) throws Exception;
    String signInWithPhoneOtp(String phone) throws Exception;
    String verifyPhoneOtp(String phone, String token) throws Exception;
    void refreshSession() throws Exception;
    void signOut();
}
