package nhom9.domain.auction;

import java.time.LocalDateTime;

public class BidRecord extends BaseEntity {
    private int auctionId;  // Đấu giá nào?
    private int bidderId;   // Ai đặt?
    private double bidAmount; // Đặt bao nhiêu?
    private LocalDateTime bidTime; // Đặt lúc nào?

    public BidRecord() {
        this.bidTime = LocalDateTime.now();
    }

    public BidRecord(int auctionId, int bidderId, double bidAmount) {
        this.auctionId = auctionId;
        this.bidderId = bidderId;
        this.bidAmount = bidAmount;//
        this.bidTime = LocalDateTime.now();
    }

    // Các Getter và Setter
    public int getAuctionId() { return auctionId; }
    public void setAuctionId(int auctionId) { this.auctionId = auctionId; }

    public int getBidderId() { return bidderId; }
    public void setBidderId(int bidderId) { this.bidderId = bidderId; }

    public double getBidAmount() { return bidAmount; }
    public void setBidAmount(double bidAmount) { this.bidAmount = bidAmount; }

    public LocalDateTime getBidTime() { return bidTime; }
}