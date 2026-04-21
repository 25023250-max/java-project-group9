package com.biddingapp.common.domain.auction;
import java.time.LocalDateTime;
import com.biddingapp.common.domain.BaseEntity;

public class Auction extends BaseEntity {

    public enum Status {
        PENDING,    // Chưa bắt đầu
        ACTIVE,     // Đang diễn ra
        ENDED,      // Đã kết thúc
        CANCELLED   // Đã hủy
    }

    private int    auctionId;
    private int    itemId;
    private int    sellerId;
    private double startPrice;
    private double currentPrice;
    private double minBidStep;       // Bước giá tối thiểu
    private double buyNowPrice;      // Giá mua ngay (0 = không áp dụng)
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Status status;

    // Auto-bidding & Anti-sniping
    private boolean autoSnipingEnabled; // Tự động gia hạn nếu có bid vào phút cuối
    private int     snipingExtendSecs;  // Số giây gia hạn (vd: 30)
    private int     winnerId;           // 0 = chưa có người thắng
    private double  winningPrice;

    // ─── Constructors ────────────────────────────────────────────────────────

    public Auction() {
        this.status             = Status.PENDING;
        this.autoSnipingEnabled = true;
        this.snipingExtendSecs  = 30;
        this.minBidStep         = 1000;
    }

    public Auction(int itemId, int sellerId, double startPrice,
                   LocalDateTime startTime, LocalDateTime endTime) {
        this();
        this.itemId       = itemId;
        this.sellerId     = sellerId;
        this.startPrice   = startPrice;
        this.currentPrice = startPrice;
        this.startTime    = startTime;
        this.endTime      = endTime;
    }

    // ─── Business Logic ──────────────────────────────────────────────────────

    /**
     * Kiểm tra xem một mức giá có hợp lệ để đặt không.
     */
    public boolean isValidBid(double bidAmount) {
        if (status != Status.ACTIVE) return false;
        return bidAmount >= currentPrice + minBidStep;
    }

    /**
     * Cập nhật giá hiện tại khi có bid mới.
     * Áp dụng anti-sniping nếu bid đến trong khoảng thời gian cuối.
     */
    public void applyBid(double bidAmount, int bidderId) {
        if (!isValidBid(bidAmount))
            throw new IllegalArgumentException("Mức giá không hợp lệ: " + bidAmount);

        this.currentPrice = bidAmount;
        this.winnerId     = bidderId;

        if (autoSnipingEnabled && isInSnipingWindow()) {
            endTime = endTime.plusSeconds(snipingExtendSecs);
        }
    }

    /**
     * Kiểm tra xem thời điểm hiện tại có nằm trong cửa sổ anti-sniping không.
     */
    public boolean isInSnipingWindow() {
        LocalDateTime now = LocalDateTime.now();
        return now.isAfter(endTime.minusSeconds(snipingExtendSecs))
                && now.isBefore(endTime);
    }

    /**
     * Kết thúc phiên đấu giá và xác định người thắng.
     */
    public void closeAuction() {
        this.status       = Status.ENDED;
        this.winningPrice = currentPrice;
    }

    /**
     * Cập nhật trạng thái theo thời gian thực.
     */
    public void refreshStatus() {
        LocalDateTime now = LocalDateTime.now();
        if (status == Status.PENDING && now.isAfter(startTime)) {
            status = Status.ACTIVE;
        } else if (status == Status.ACTIVE && now.isAfter(endTime)) {
            closeAuction();
        }
    }

    // ─── Getters & Setters ───────────────────────────────────────────────────

    public int getAuctionId()                       { return auctionId; }
    public void setAuctionId(int auctionId)         { this.auctionId = auctionId; }

    public int getItemId()                          { return itemId; }
    public void setItemId(int itemId)               { this.itemId = itemId; }

    public int getSellerId()                        { return sellerId; }
    public void setSellerId(int sellerId)           { this.sellerId = sellerId; }

    public double getStartPrice()                   { return startPrice; }
    public void setStartPrice(double startPrice)    { this.startPrice = startPrice; }

    public double getCurrentPrice()                 { return currentPrice; }
    public void setCurrentPrice(double p)           { this.currentPrice = p; }

    public double getMinBidStep()                   { return minBidStep; }
    public void setMinBidStep(double minBidStep)    { this.minBidStep = minBidStep; }

    public double getBuyNowPrice()                  { return buyNowPrice; }
    public void setBuyNowPrice(double buyNowPrice)  { this.buyNowPrice = buyNowPrice; }

    public LocalDateTime getStartTime()             { return startTime; }
    public void setStartTime(LocalDateTime t)       { this.startTime = t; }

    public LocalDateTime getEndTime()               { return endTime; }
    public void setEndTime(LocalDateTime t)         { this.endTime = t; }

    public Status getStatus()                       { return status; }
    public void setStatus(Status status)            { this.status = status; }

    public boolean isAutoSnipingEnabled()           { return autoSnipingEnabled; }
    public void setAutoSnipingEnabled(boolean b)    { this.autoSnipingEnabled = b; }

    public int getSnipingExtendSecs()               { return snipingExtendSecs; }
    public void setSnipingExtendSecs(int secs)      { this.snipingExtendSecs = secs; }

    public int getWinnerId()                        { return winnerId; }
    public void setWinnerId(int winnerId)           { this.winnerId = winnerId; }

    public double getWinningPrice()                 { return winningPrice; }
    public void setWinningPrice(double p)           { this.winningPrice = p; }

    @Override
    public String toString() {
        return String.format(
                "Auction{id=%d, itemId=%d, currentPrice=%.0f, status=%s, endTime=%s}",
                auctionId, itemId, currentPrice, status, endTime
        );
    }
}