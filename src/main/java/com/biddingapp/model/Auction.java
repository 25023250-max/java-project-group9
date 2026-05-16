package com.biddingapp.model;

import java.time.LocalDateTime;

public class Auction {
    private final String id;
    private String productId;
    private long startPrice;
    private long currentPrice;
    private long minStep;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private DomainEnums.AuctionStatus status;
    private String winnerId;
    private String leadingBidderId;
    private LocalDateTime createdAt;

    public Auction(String id, String productId, long startPrice, long currentPrice, long minStep,
                   LocalDateTime startTime, LocalDateTime endTime, DomainEnums.AuctionStatus status,
                   String winnerId, String leadingBidderId, LocalDateTime createdAt) {
        this.id = id;
        this.productId = productId;
        this.startPrice = startPrice;
        this.currentPrice = currentPrice;
        this.minStep = minStep;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.winnerId = winnerId;
        this.leadingBidderId = leadingBidderId;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public long getStartPrice() { return startPrice; }
    public void setStartPrice(long startPrice) { this.startPrice = startPrice; }
    public long getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(long currentPrice) { this.currentPrice = currentPrice; }
    public long getMinStep() { return minStep; }
    public void setMinStep(long minStep) { this.minStep = minStep; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public DomainEnums.AuctionStatus getStatus() { return status; }
    public void setStatus(DomainEnums.AuctionStatus status) { this.status = status; }
    public String getWinnerId() { return winnerId; }
    public void setWinnerId(String winnerId) { this.winnerId = winnerId; }
    public String getLeadingBidderId() { return leadingBidderId; }
    public void setLeadingBidderId(String leadingBidderId) { this.leadingBidderId = leadingBidderId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
