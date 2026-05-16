package com.biddingapp.model;

import java.time.LocalDateTime;

public class WalletTransaction {
    private final String id;
    private String userId;
    private DomainEnums.WalletTransactionType type;
    private long amount;
    private String description;
    private LocalDateTime createdAt;

    public WalletTransaction(String id, String userId, DomainEnums.WalletTransactionType type, long amount,
                             String description, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public DomainEnums.WalletTransactionType getType() { return type; }
    public long getAmount() { return amount; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
