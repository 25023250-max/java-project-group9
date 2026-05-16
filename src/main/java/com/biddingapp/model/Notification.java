package com.biddingapp.model;

import java.time.LocalDateTime;

public class Notification {
    private final String id;
    private String userId;
    private String title;
    private String content;
    private DomainEnums.NotificationType type;
    private boolean read;
    private LocalDateTime createdAt;

    public Notification(String id, String userId, String title, String content,
                        DomainEnums.NotificationType type, boolean read, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.content = content;
        this.type = type;
        this.read = read;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public DomainEnums.NotificationType getType() { return type; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
