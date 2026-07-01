package com.hermes.chat;

public class ChatMessage {
    private final String text;
    private final boolean isUser;
    private final String timestamp;
    private int status;
    // File attachment fields
    private String fileUrl;
    private String fileName;
    private String fileMime;
    private long fileSize;

    public ChatMessage(String text, boolean isUser, String timestamp, int status) {
        this.text = text;
        this.isUser = isUser;
        this.timestamp = timestamp;
        this.status = status;
    }

    public ChatMessage(String text, boolean isUser, String timestamp, int status,
                       String fileUrl, String fileName, String fileMime, long fileSize) {
        this.text = text;
        this.isUser = isUser;
        this.timestamp = timestamp;
        this.status = status;
        this.fileUrl = fileUrl;
        this.fileName = fileName;
        this.fileMime = fileMime;
        this.fileSize = fileSize;
    }

    public String getText() { return text; }
    public boolean isUser() { return isUser; }
    public String getTimestamp() { return timestamp; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getFileUrl() { return fileUrl; }
    public String getFileName() { return fileName; }
    public String getFileMime() { return fileMime; }
    public long getFileSize() { return fileSize; }
    public boolean hasFile() { return fileUrl != null && !fileUrl.isEmpty(); }
}
