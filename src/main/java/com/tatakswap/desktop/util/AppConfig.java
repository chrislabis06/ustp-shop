package com.tatakswap.desktop.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class AppConfig {
    private final String supabaseUrl;
    private final String publishableKey;

    public AppConfig() {
        Properties properties = new Properties();
        Path localConfig = Path.of(System.getProperty("user.dir"), "config.properties");
        Path userConfig = Path.of(System.getProperty("user.home"), ".tatakswap", "config.properties");
        Path configFile = Files.isRegularFile(localConfig) ? localConfig : userConfig;
        if (Files.isRegularFile(configFile)) {
            try (InputStream input = Files.newInputStream(configFile)) {
                properties.load(input);
            } catch (IOException exception) {
                throw new IllegalStateException("Could not read " + configFile, exception);
            }
        }

        supabaseUrl = validateSupabaseUrl(value("NEXT_PUBLIC_SUPABASE_URL", properties.getProperty("supabase.url")));
        String key = value("NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY",
                properties.getProperty("supabase.publishableKey"));
        if (key.isBlank()) {
            key = value("NEXT_PUBLIC_SUPABASE_ANON_KEY", properties.getProperty("supabase.anonKey"));
        }
        publishableKey = key;
    }

    public String supabaseUrl() {
        return supabaseUrl;
    }

    public String publishableKey() {
        return publishableKey;
    }

    public static String validateSupabaseUrl(String value) {
        String url=value==null?"":value.trim().replaceFirst("/+$", "");
        if(url.isBlank())return "";
        try {
            java.net.URI uri=java.net.URI.create(url);
            String scheme=uri.getScheme(),host=uri.getHost();
            boolean local="localhost".equalsIgnoreCase(host)||"127.0.0.1".equals(host);
            if(host==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null
                    || !("https".equalsIgnoreCase(scheme)||(local&&"http".equalsIgnoreCase(scheme))))throw new IllegalArgumentException();
            return url;
        } catch(Exception ex) {
            throw new IllegalArgumentException("Invalid Supabase URL. Use an https:// project URL (http://localhost is allowed for local development).",ex);
        }
    }

    public static String startupConfigurationHelp(Throwable error) {
        for (Throwable cause=error;cause!=null;cause=cause.getCause()) {
            String message=cause.getMessage();
            if (message!=null&&message.startsWith("Invalid Supabase URL.")) {
                return message+"\n\nUpdate ~/.tatakswap/config.properties (supabase.url), or set NEXT_PUBLIC_SUPABASE_URL. Use your Supabase project's HTTPS URL. HTTP is allowed only for localhost or 127.0.0.1 during local development.";
            }
        }
        return null;
    }

    private static String value(String environmentName, String configuredValue) {
        String environmentValue = System.getenv(environmentName);
        String value = environmentValue == null || environmentValue.isBlank()
                ? configuredValue
                : environmentValue;
        return value == null ? "" : value.trim();
    }
}
