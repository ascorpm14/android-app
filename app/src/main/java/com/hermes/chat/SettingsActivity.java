package com.hermes.chat;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {

    private EditText clientIdEdit;
    private TextView serverInfoText, proxyUrlText, lockMessageText;
    private static final String PROXY_URL = "http://164.132.227.189:8090";
    private static final String API_KEY = "hermes-android-secret-key-2026";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        clientIdEdit = findViewById(R.id.clientIdEdit);
        serverInfoText = findViewById(R.id.serverInfoText);
        proxyUrlText = findViewById(R.id.proxyUrlText);
        lockMessageText = findViewById(R.id.lockMessageText);

        // Show server info (read-only)
        serverInfoText.setText("Proxy multi-tenant @AsTech v3.0");

        SharedPreferences prefs = getSharedPreferences("hermes_chat", MODE_PRIVATE);

        // --- Client ID: Build-time hardcoded or editable? ---
        boolean editable = ClientConfig.isClientIdEditable();
        String effectiveId;

        if (editable) {
            // User can edit — load from SharedPreferences or generate default
            String savedId = prefs.getString("client_id", "");
            if (savedId.isEmpty()) {
                savedId = android.provider.Settings.Secure.getString(
                    getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
                if (savedId == null || savedId.isEmpty()) {
                    savedId = "client_" + System.currentTimeMillis();
                }
            }
            effectiveId = savedId;
            if (lockMessageText != null) {
                lockMessageText.setVisibility(android.view.View.GONE);
            }
        } else {
            // Hardcoded by builder — field is read-only
            effectiveId = ClientConfig.getClientId(this);
            clientIdEdit.setEnabled(false);
            clientIdEdit.setTextColor(Color.GRAY);
            if (lockMessageText != null) {
                lockMessageText.setVisibility(android.view.View.VISIBLE);
                lockMessageText.setText("🔒 ID Client verrouillé par le constructeur");
                lockMessageText.setTextColor(Color.parseColor("#2196F3")); // Blue
            }
        }

        clientIdEdit.setText(effectiveId);

        // Show the fixed proxy URL
        proxyUrlText.setText(PROXY_URL);

        // Save button — if locked, just saves the build value to preferences
        findViewById(R.id.saveButton).setOnClickListener(v -> {
            String clientId = clientIdEdit.getText().toString().trim();
            if (clientId.isEmpty()) {
                Toast.makeText(this, "❌ L'ID Client ne peut pas être vide", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit()
                .putString("client_id", clientId)
                .putString("server_url", PROXY_URL)
                .putString("api_key", API_KEY)
                .apply();
            Toast.makeText(this, "✅ ID Client enregistré : " + clientId, Toast.LENGTH_SHORT).show();
            finish();
        });

        // Test connection button
        findViewById(R.id.testButton).setOnClickListener(v -> {
            String clientId = clientIdEdit.getText().toString().trim();
            if (clientId.isEmpty()) {
                Toast.makeText(this, "❌ Entre d'abord un ID Client", Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, "Test de connexion...", Toast.LENGTH_SHORT).show();
            new Thread(() -> {
                try {
                    java.net.URL u = new java.net.URL(PROXY_URL + "/v1/models");
                    java.net.HttpURLConnection c = (java.net.HttpURLConnection) u.openConnection();
                    c.setRequestProperty("Authorization", "Bearer " + API_KEY);
                    c.setRequestProperty("X-Client-ID", clientId);
                    c.setConnectTimeout(10000);
                    int code = c.getResponseCode();
                    runOnUiThread(() -> {
                        if (code == 200) {
                            Toast.makeText(this, "✅ Connecté ! ID Client: " + clientId, Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "⚠️ Code serveur: " + code, Toast.LENGTH_LONG).show();
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(this, "❌ " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            }).start();
        });
    }
}
