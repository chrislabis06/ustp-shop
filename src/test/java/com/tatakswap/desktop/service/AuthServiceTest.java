package com.tatakswap.desktop.service;

import org.junit.jupiter.api.Test;

import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {
    @Test void acceptsValidEmailsAcrossDomains(){
        assertTrue(AuthService.validEmail("person@example.com"));
        assertTrue(AuthService.validEmail("student@ustp.edu.ph"));
        assertFalse(AuthService.validEmail("person@localhost"));
        assertFalse(AuthService.validEmail("not-an-email"));
    }

    @Test void startupRestoresPreviouslySavedSession() throws Exception {
        Preferences preferences = Preferences.userRoot().node(
                "/com/tatakswap/desktop/test/auth-" + java.util.UUID.randomUUID());
        try {
            preferences.put("access_token", "old-access-token");
            preferences.put("refresh_token", "old-refresh-token");
            preferences.put("user_id", "old-user");
            preferences.put("email", "old@example.com");
            preferences.putLong("expires_at", Long.MAX_VALUE);
            preferences.flush();

            AuthService auth = new AuthService(preferences);

            assertTrue(auth.signedIn());
            assertEquals("old-access-token", auth.accessToken());
            assertEquals("old-user", auth.userId());
            assertEquals("old@example.com", auth.email());
            assertEquals("old-refresh-token", preferences.get("refresh_token", ""));
            assertEquals(Long.MAX_VALUE, preferences.getLong("expires_at", 0));
        } finally {
            preferences.removeNode();
        }
    }

    @Test void signOutClearsAllSessionFields() throws Exception {
        Preferences preferences = Preferences.userRoot().node(
                "/com/tatakswap/desktop/test/signout-" + java.util.UUID.randomUUID());
        try {
            AuthService auth = new AuthService(preferences);
            preferences.put("refresh_token", "refresh-token");
            preferences.put("user_id", "user");
            preferences.put("email", "user@example.com");
            preferences.putLong("expires_at", 123L);

            auth.signOut();

            assertFalse(auth.signedIn());
            assertEquals("", preferences.get("refresh_token", ""));
            assertEquals("", auth.userId());
            assertEquals("", auth.email());
            assertEquals(0, preferences.getLong("expires_at", 0));
        } finally {
            preferences.removeNode();
        }
    }
}
