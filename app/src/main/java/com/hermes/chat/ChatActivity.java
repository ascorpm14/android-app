package com.hermes.chat;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView messagesList;
    private MessageAdapter messageAdapter;
    private List<ChatMessage> messages = new ArrayList<>();
    private EditText messageInput;
    private ImageButton sendBtn, micBtn;
    private TextView contactStatus;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private String serverUrl;
    private String apiKey;
    private String clientId;
    private static final String PROXY_URL = "http://164.132.227.189:8090";
    private String uploadUrl = PROXY_URL;

    private final ActivityResultLauncher<Intent> filePickerLauncher =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                Uri uri = result.getData().getData();
                if (uri != null) handleFilePicked(uri);
            }
        });

    private String systemPrompt = 
        "Tu es Hermes Agent, un assistant IA amical intégré dans une app Android.\n\n" +
        "🎨 **FORMATAGE DISPONIBLE DANS TES RÉPONSES :**\n" +
        "Tu peux utiliser du HTML directement dans tes réponses :\n\n" +
        "- <h1>Titre</h1> / <h2>Titre</h2> / <h3>Titre</h3> — Titres de différentes tailles\n" +
        "- <b>gras</b> — Texte en gras\n" +
        "- <i>italique</i> — Texte en italique\n" +
        "- <u>souligné</u> — Texte souligné\n" +
        "- <br> — Saut de ligne\n" +
        "- <span style='color:#FF0000'>rouge</span> — Texte coloré (utilise les codes hex #FF0000, #00AA00, #0000FF, etc.)\n" +
        "- <ul><li>item 1</li><li>item 2</li></ul> — Listes à puces\n" +
        "- <ol><li>item 1</li><li>item 2</li></ol> — Listes numérotées\n" +
        "- <code>code</code> — Code inline\n" +
        "- <pre>code block</pre> — Bloc de code\n" +
        "- <blockquote>citation</blockquote> — Citation\n" +
        "- <big>grand texte</big> — Texte agrandi\n" +
        "- <small>petit texte</small> — Petit texte\n\n" +
        "Exemple : <h2>👋 Bienvenue !</h2><br>Voici un <b>exemple</b> avec du <span style='color:#128C7E'>vert WhatsApp</span> !<br><ul><li>Option 1</li><li>Option 2</li></ul>\n\n" +
        "Utilise le HTML pour rendre tes réponses riches et stylées. Réponds toujours en français.";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        messagesList = findViewById(R.id.messagesList);
        messageInput = findViewById(R.id.messageInput);
        sendBtn = findViewById(R.id.sendBtn);
        micBtn = findViewById(R.id.micBtn);
        ImageButton attachBtn = findViewById(R.id.attachBtn);
        contactStatus = findViewById(R.id.contactStatus);
        ImageButton settingsBtn = findViewById(R.id.settingsBtn);

        messagesList.setLayoutManager(new LinearLayoutManager(this));
        messageAdapter = new MessageAdapter(messages);
        messagesList.setAdapter(messageAdapter);

        loadSettings();
        loadHistory();

        // Toolbar buttons
        findViewById(R.id.cronBtn).setOnClickListener(v -> {
            android.content.Intent i = new android.content.Intent(this, CronJobsActivity.class);
            startActivity(i);
        });
        findViewById(R.id.reportsBtn).setOnClickListener(v -> {
            android.content.Intent i = new android.content.Intent(this, ReportsActivity.class);
            startActivity(i);
        });
        findViewById(R.id.settingsBtn).setOnClickListener(v -> {
            android.content.Intent i = new android.content.Intent(this, SettingsActivity.class);
            startActivity(i);
        });

        // Input controls
        sendBtn.setOnClickListener(v -> sendMessage());
        micBtn.setOnClickListener(v -> {});
        attachBtn.setOnClickListener(v -> openFilePicker());

        messageInput.setOnEditorActionListener((v, actionId, event) -> {
            sendMessage();
            return true;
        });
        messageInput.setOnKeyListener((v, keyCode, event) -> { updateSendButton(); return false; });
        messageInput.setOnClickListener(v -> updateSendButton());

        contactStatus.setText("en ligne");
        contactStatus.setTextColor(0xFF25D366);

        // Welcome message if no history
        if (messages.isEmpty()) {
            addBotMessage("🤖 **Bienvenue !**<br><br>" +
                "Je suis Hermes Agent, connecté au serveur.<br><br>" +
                "Tu peux utiliser des <span style='color:#128C7E'><b>styles</b></span> dans mes réponses :<br>" +
                "<ul>" +
                "<li><b>Gras</b>, <i>italique</i>, <u>souligné</u></li>" +
                "<li><span style='color:#FF0000'>Couleurs</span> <span style='color:#0000FF'>variées</span></li>" +
                "<li>Listes à puces et numérotées</li>" +
                "<li>Titres et sous-titres</li>" +
                "</ul><br>" +
                "Pose-moi une question !");
        }

        createNotificationChannel();
        startReportPolling();
    }

    private void loadSettings() {
        SharedPreferences prefs = getSharedPreferences("hermes_chat", MODE_PRIVATE);
        serverUrl = prefs.getString("server_url", PROXY_URL);
        apiKey = prefs.getString("api_key", "hermes-android-secret-key-2026");
        clientId = ClientConfig.getClientId(this);
        uploadUrl = serverUrl;
    }

    private void loadHistory() {
        SharedPreferences prefs = getSharedPreferences("hermes_history", MODE_PRIVATE);
        int count = prefs.getInt("message_count", 0);
        if (count == 0) return;

        for (int i = 0; i < count; i++) {
            String text = prefs.getString("msg_text_" + i, "");
            boolean isUser = prefs.getBoolean("msg_user_" + i, false);
            String ts = prefs.getString("msg_ts_" + i, "");
            if (!text.isEmpty()) {
                messages.add(new ChatMessage(text, isUser, ts, MessageAdapter.STATUS_READ));
            }
        }
        messageAdapter.notifyDataSetChanged();
        if (!messages.isEmpty()) {
            messagesList.smoothScrollToPosition(messages.size() - 1);
        }
    }

    private void saveHistory() {
        SharedPreferences prefs = getSharedPreferences("hermes_history", MODE_PRIVATE);
        SharedPreferences.Editor ed = prefs.edit();
        // Keep only last 100 messages
        int start = Math.max(0, messages.size() - 100);
        List<ChatMessage> toSave = messages.subList(start, messages.size());
        ed.putInt("message_count", toSave.size());
        for (int i = 0; i < toSave.size(); i++) {
            ChatMessage msg = toSave.get(i);
            ed.putString("msg_text_" + i, msg.getText());
            ed.putBoolean("msg_user_" + i, msg.isUser());
            ed.putString("msg_ts_" + i, msg.getTimestamp());
        }
        ed.apply();
    }

    private void updateSendButton() {
        boolean hasText = messageInput.getText().toString().trim().length() > 0;
        sendBtn.setVisibility(hasText ? View.VISIBLE : View.GONE);
        micBtn.setVisibility(hasText ? View.GONE : View.VISIBLE);
    }

    private void addBotMessage(String html) {
        String now = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        messages.add(new ChatMessage(html, false, now, MessageAdapter.STATUS_READ));
        messageAdapter.notifyItemInserted(messages.size() - 1);
        messagesList.smoothScrollToPosition(messages.size() - 1);
        saveHistory();
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        String[] mimeTypes = {
            "image/*", "text/plain", "application/pdf",
            "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/zip", "application/x-rar-compressed"
        };
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        filePickerLauncher.launch(intent);
    }

    private void handleFilePicked(Uri uri) {
        String fileName = getFileName(uri);
        String mimeType = getContentResolver().getType(uri);
        contactStatus.setText("Upload en cours…");
        contactStatus.setTextColor(0xFF25D366);
        uploadFile(uri, fileName, mimeType);
    }

    private String getFileName(Uri uri) {
        String name = "fichier";
        try (android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = cursor.getString(idx);
            }
        } catch (Exception ignored) {}
        return name;
    }

    private void uploadFile(Uri uri, String fileName, String mimeType) {
        executor.execute(() -> {
            try {
                // Read file bytes
                java.io.InputStream is = getContentResolver().openInputStream(uri);
                if (is == null) { failUpload("Impossible de lire le fichier"); return; }
                byte[] fileBytes = new byte[is.available()];
                is.read(fileBytes);
                is.close();

                // Build multipart request
                String boundary = "---BOUNDARY" + System.currentTimeMillis();
                URL url = new URL(uploadUrl + "/api/upload");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                if (clientId != null && !clientId.isEmpty()) {
                    conn.setRequestProperty("X-Client-ID", clientId);
                }
                conn.setDoOutput(true);
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(60000);

                java.io.OutputStream os = conn.getOutputStream();
                java.io.Writer writer = new java.io.OutputStreamWriter(os, "UTF-8");

                writer.write("--" + boundary + "\r\n");
                writer.write("Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n");
                writer.write("Content-Type: " + mimeType + "\r\n\r\n");
                writer.flush();
                os.write(fileBytes);
                os.flush();
                writer.write("\r\n--" + boundary + "--\r\n");
                writer.flush();
                writer.close();
                os.close();

                int code = conn.getResponseCode();
                StringBuilder resp = new StringBuilder();
                java.util.Scanner sc;
                try { sc = new java.util.Scanner(conn.getInputStream()); }
                catch (Exception e) { sc = new java.util.Scanner(conn.getErrorStream()); }
                while (sc.hasNextLine()) resp.append(sc.nextLine());
                sc.close();

                if (code >= 200 && code < 300) {
                    JSONObject json = new JSONObject(resp.toString());
                    JSONArray arr = json.getJSONArray("uploaded");
                    if (arr.length() > 0) {
                        JSONObject f = arr.getJSONObject(0);
                        final String fileUrl = f.getString("url");
                        final String savedName = f.optString("saved_as", fileName);
                        final long fileSize = f.optLong("size", 0);

                        mainHandler.post(() -> {
                            String ts = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
                            String caption = "📎 Fichier envoyé";
                            ChatMessage msg = new ChatMessage(caption, true, ts, MessageAdapter.STATUS_SENT,
                                fileUrl, savedName, mimeType, fileSize);
                            messages.add(msg);
                            messageAdapter.notifyItemInserted(messages.size() - 1);
                            messagesList.smoothScrollToPosition(messages.size() - 1);
                            saveHistory();
                            contactStatus.setText("en ligne");
                            contactStatus.setTextColor(0xFF25D366);
                        });
                    }
                } else {
                    final String err = resp.toString();
                    mainHandler.post(() -> failUpload("Erreur " + code + ": " + err));
                }

            } catch (Exception e) {
                mainHandler.post(() -> failUpload(e.getMessage()));
            }
        });
    }

    private void failUpload(String reason) {
        String ts = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        messages.add(new ChatMessage("❌ **Échec upload** : " + reason, false, ts, MessageAdapter.STATUS_READ));
        messageAdapter.notifyItemInserted(messages.size() - 1);
        messagesList.smoothScrollToPosition(messages.size() - 1);
        contactStatus.setText("en ligne");
        contactStatus.setTextColor(0xFF25D366);
    }

    private void addUserMessage(String text) {
        String now = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        ChatMessage msg = new ChatMessage(text, true, now, MessageAdapter.STATUS_SENT);
        messages.add(msg);
        messageAdapter.notifyItemInserted(messages.size() - 1);
        messagesList.smoothScrollToPosition(messages.size() - 1);

        // Animate checkmarks
        int idx = messages.indexOf(msg);
        mainHandler.postDelayed(() -> {
            if (idx < messages.size()) {
                messages.get(idx).setStatus(MessageAdapter.STATUS_DELIVERED);
                messageAdapter.notifyItemChanged(idx);
            }
        }, 500);
        mainHandler.postDelayed(() -> {
            if (idx < messages.size()) {
                messages.get(idx).setStatus(MessageAdapter.STATUS_READ);
                messageAdapter.notifyItemChanged(idx);
            }
        }, 1500);
    }

    private void sendMessage() {
        final String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) return;

        messageInput.setText("");
        updateSendButton();
        addUserMessage(text);

        contactStatus.setText("écrit…");
        contactStatus.setTextColor(0xFF25D366);

        final String url = serverUrl;
        final String key = apiKey;
        final String cid = clientId;
        final String prompt = systemPrompt;

        executor.execute(() -> {
            try {
                JSONArray chatMessages = new JSONArray();
                JSONObject sysMsg = new JSONObject();
                sysMsg.put("role", "system");
                sysMsg.put("content", prompt);
                chatMessages.put(sysMsg);

                // Send context (last 20 messages max)
                int start = Math.max(0, messages.size() - 20);
                for (int i = start; i < messages.size(); i++) {
                    ChatMessage m = messages.get(i);
                    JSONObject o = new JSONObject();
                    o.put("role", m.isUser() ? "user" : "assistant");
                    o.put("content", m.getText());
                    chatMessages.put(o);
                }

                JSONObject body = new JSONObject();
                body.put("model", "hermes");
                body.put("messages", chatMessages);
                body.put("temperature", 0.7);
                body.put("max_tokens", 4096);
                body.put("stream", false);

                URL apiUrl = new URL(url + "/v1/chat/completions");
                HttpURLConnection conn = (HttpURLConnection) apiUrl.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Authorization", "Bearer " + key);
                if (!cid.isEmpty()) {
                    conn.setRequestProperty("X-Client-ID", cid);
                }
                conn.setDoOutput(true);
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(120000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                StringBuilder response = new StringBuilder();
                java.util.Scanner scanner;
                try {
                    scanner = new java.util.Scanner(conn.getInputStream());
                } catch (Exception e) {
                    scanner = new java.util.Scanner(conn.getErrorStream());
                }
                while (scanner.hasNextLine()) response.append(scanner.nextLine());
                scanner.close();

                String reply;
                if (code >= 200 && code < 300) {
                    JSONObject json = new JSONObject(response.toString());
                    reply = json.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");
                } else {
                    reply = "❌ **Erreur " + code + "**<br>" +
                            "Le serveur a répondu avec une erreur. Vérifie les paramètres (⋮).";
                }

                final String finalReply = reply;
                mainHandler.post(() -> {
                    addBotMessage(finalReply);
                    contactStatus.setText("en ligne");
                    contactStatus.setTextColor(0xFF25D366);
                });

            } catch (Exception e) {
                mainHandler.post(() -> {
                    addBotMessage("❌ **Erreur de connexion**<br><br>" +
                        "Impossible de joindre le serveur :<br>" +
                        "<code>" + e.getMessage() + "</code><br><br>" +
                        "Vérifie que le gateway est lancé et que l'URL est correcte dans les paramètres (⋮).");
                    contactStatus.setText("en ligne");
                    contactStatus.setTextColor(0xFF25D366);
                });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSettings();
        // Refresh adapter in case settings changed
        messageAdapter.notifyDataSetChanged();
    }

    private static final String CHANNEL_ID = "cron_reports";
    private static final int NOTIF_ID = 1001;
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private boolean polling = false;

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
            CHANNEL_ID, "Rapports Cron",
            NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Notifications de tâches cron accomplies");
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.createNotificationChannel(channel);
    }

    private void startReportPolling() {
        polling = true;
        pollHandler.postDelayed(pollRunnable, 30000);
    }

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!polling) return;
            checkForNewReports();
            pollHandler.postDelayed(this, 30000);
        }
    };

    private void checkForNewReports() {
        executor.execute(() -> {
            try {
                URL url = new URL(serverUrl + "/api/reports");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(8000);
                StringBuilder r = new StringBuilder();
                java.util.Scanner s = new java.util.Scanner(c.getInputStream());
                while (s.hasNextLine()) r.append(s.nextLine());
                s.close();
                JSONObject json = new JSONObject(r.toString());
                JSONArray arr = json.getJSONArray("reports");
                int count = arr.length();

                SharedPreferences prefs = getSharedPreferences("cron_notif", MODE_PRIVATE);
                int lastCount = prefs.getInt("last_report_count", 0);
                String lastKey = prefs.getString("last_report_key", "");

                // Build a unique key from all reports
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject j = arr.getJSONObject(i);
                    sb.append(j.optString("job_id")).append("|")
                      .append(j.optString("last_run")).append(";");
                }
                String currentKey = sb.toString();

                if (!currentKey.equals(lastKey) && !lastKey.isEmpty()) {
                    // New report detected! Show notification
                    String title = "✅ Tâche accomplie";
                    String message = count + " rapports disponibles — appuie pour voir";
                    if (count > 0) {
                        JSONObject latest = arr.getJSONObject(0);
                        String jobId = latest.optString("job_id", "");
                        String status = latest.optString("last_status", "");
                        title = status.equals("ok") ? "✅ Cron terminé avec succès" : "❌ Cron en échec";
                        message = "Job: " + jobId + " — " + status;
                    }

                    final String notifTitle = title;
                    final String notifMsg = message;
                    mainHandler.post(() -> showNotification(notifTitle, notifMsg));
                }

                prefs.edit().putInt("last_report_count", count).putString("last_report_key", currentKey).apply();

            } catch (Exception ignored) {}
        });
    }

    private void showNotification(String title, String message) {
        Intent intent = new Intent(this, ReportsActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi);

        try {
            NotificationManagerCompat.from(this).notify(NOTIF_ID, builder.build());
        } catch (Exception ignored) {}
    }

    @Override
    protected void onStop() {
        super.onStop();
        polling = false;
        pollHandler.removeCallbacks(pollRunnable);
    }
}
