package com.biddingapp.model;

import java.time.LocalDateTime;

public class AdminLog {
    private final String id;
    private String adminId;
    private String action;
    private String description;
    private LocalDateTime createdAt;
// Hòa đẹp trai và hoan bú lồn
    public AdminLog(String id, String adminId, String action, String description, LocalDateTime createdAt) {
        this.id = id;
        this.adminId = adminId;
        this.action = action;
        this.description = description;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getAdminId() { return adminId; }
    public String getAction() { return action; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
