package com.hermes.chat;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * ClientConfig — utility class for hardcoded (build-time) client ID.
 *
 * Priority order:
 * 1. BuildConfig.BUILD_CLIENT_ID (injected at build time via gradle -PclientId=xxx)
 * 2. SharedPreferences fallback (legacy user-entered value)
 */
public class ClientConfig {

    private static final String DEFAULT_CLIENT_ID = "client_default";

    /**
     * Get the effective client ID.
     * Returns BuildConfig.BUILD_CLIENT_ID if it's not the default value.
     * Falls back to SharedPreferences otherwise.
     */
    public static String getClientId(Context context) {
        String buildClientId = BuildConfig.BUILD_CLIENT_ID;

        // If the build-time value is set and is not the placeholder default, use it
        if (buildClientId != null && !buildClientId.isEmpty() && !DEFAULT_CLIENT_ID.equals(buildClientId)) {
            return buildClientId;
        }

        // Fallback to SharedPreferences
        SharedPreferences prefs = context.getSharedPreferences("hermes_chat", Context.MODE_PRIVATE);
        String savedId = prefs.getString("client_id", "");

        if (savedId.isEmpty()) {
            // Generate a unique default based on Android ID
            savedId = android.provider.Settings.Secure.getString(
                context.getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
            if (savedId == null || savedId.isEmpty()) {
                savedId = "client_" + System.currentTimeMillis();
            }
        }

        return savedId;
    }

    /**
     * Check whether the client ID is locked by the builder (hardcoded at build time).
     * Returns true only when a custom (non-default) build-time client ID was injected.
     */
    public static boolean isClientIdEditable() {
        String buildClientId = BuildConfig.BUILD_CLIENT_ID;
        return buildClientId == null || buildClientId.isEmpty() || DEFAULT_CLIENT_ID.equals(buildClientId);
    }

    /**
     * Returns the build-time client ID, or null if using the default.
     */
    public static String getBuildClientId() {
        String buildClientId = BuildConfig.BUILD_CLIENT_ID;
        if (buildClientId != null && !buildClientId.isEmpty() && !DEFAULT_CLIENT_ID.equals(buildClientId)) {
            return buildClientId;
        }
        return null;
    }
}
