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

    // Hàm khởi tạo không tham số
    public Auction() {
        this.bidHistory = new ArrayList<>();
        this.status = Status.PENDING;
    }

    // Hàm khởi tạo đầy đủ tham số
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

    // Kiểm tra xem phiên đã hết thời gian chưa
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(endTime);
    }

    // Hàm bổ sung: Thêm một lượt đặt giá mới vào cuốn sổ lịch sử đấu giá
    public void addBidRecord(BidRecord record) {
        if (this.bidHistory == null) {
            this.bidHistory = new ArrayList<>();
        }
        this.bidHistory.add(record);
    }

    // --- ĐẦY ĐỦ CÁC HÀM GETTER VÀ SETTER (Để BiddingService gọi không bị báo đỏ) ---

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public int getSellerId() { return sellerId; }
    public void setSellerId(int sellerId) { this.sellerId = sellerId; }

    public double getStartPrice() { return startPrice; }
    public void setStartPrice(double startPrice) { this.startPrice = startPrice; }

    public double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(double currentPrice) { this.currentPrice = currentPrice; }

    public double getMinBidStep() { return minBidStep; }
    public void setMinBidStep(double minBidStep) { this.minBidStep = minBidStep; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public int getWinnerId() { return winnerId; }
    public void setWinnerId(int winnerId) { this.winnerId = winnerId; }

    public List<BidRecord> getBidHistory() { return bidHistory; }
    public void setBidHistory(List<BidRecord> bidHistory) { this.bidHistory = bidHistory; }
}