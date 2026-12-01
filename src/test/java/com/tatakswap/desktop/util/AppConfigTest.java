package com.tatakswap.desktop.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {
    @Test void acceptsHttpsAndLocalDevelopmentUrls(){
        assertEquals("https://example.supabase.co",AppConfig.validateSupabaseUrl("https://example.supabase.co/"));
        assertEquals("http://localhost:54321",AppConfig.validateSupabaseUrl("http://localhost:54321"));
        assertEquals("http://127.0.0.1:54321",AppConfig.validateSupabaseUrl("http://127.0.0.1:54321"));
    }
    @Test void rejectsMalformedOrInsecureRemoteUrls(){
        assertThrows(IllegalArgumentException.class,()->AppConfig.validateSupabaseUrl("https://"));
        assertThrows(IllegalArgumentException.class,()->AppConfig.validateSupabaseUrl("http://example.com"));
        assertThrows(IllegalArgumentException.class,()->AppConfig.validateSupabaseUrl("ftp://example.com"));
    }

    @Test void providesActionableHelpForWrappedStartupUrlErrors(){
        RuntimeException startupError=new RuntimeException("FXML initialization failed",
                new IllegalArgumentException("Invalid Supabase URL. Use an https:// project URL."));

        String help=AppConfig.startupConfigurationHelp(startupError);

        assertNotNull(help);
        assertTrue(help.contains("~/.tatakswap/config.properties"));
        assertTrue(help.contains("NEXT_PUBLIC_SUPABASE_URL"));
        assertTrue(help.contains("https://"));
    }
}
