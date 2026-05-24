package com.biddingapp.common.domain.auction;

import com.biddingapp.common.domain.BaseEntity;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Auction extends BaseEntity {
    public enum Status { PENDING, ONGOING, FINISHED, CANCELLED }

    private int itemId;
    private int sellerId;
    private double startPrice;
    private double currentPrice;
    private double minBidStep;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Status status;
    private int winnerId;
    private List<BidRecord> bidHistory;

    public Auction() {
        this.bidHistory = new ArrayList<>();
        this.status = Status.PENDING;
    }

    public Auction(int itemId, int sellerId, double startPrice, double minBidStep, LocalDateTime startTime, LocalDateTime endTime) {
        super();
        this.itemId = itemId;
        this.sellerId = sellerId;
        this.startPrice = startPrice;
        this.currentPrice = startPrice;
        this.minBidStep = minBidStep;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = Status.PENDING;
        this.bidHistory = new ArrayList<>();
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(endTime);
    }
    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public List<BidRecord> getBidHistory() { return bidHistory; }

    public double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(double currentPrice) { this.currentPrice = currentPrice; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public double getMinBidStep() { return minBidStep; }

    public LocalDateTime getEndTime() { return endTime; }

    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public void setWinnerId(int winnerId) { this.winnerId = winnerId; }
    public int getWinnerId() { return winnerId; }
}
