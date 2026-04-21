package com.biddingapp.common.domain.auction;
import java.time.LocalDateTime;
import com.biddingapp.common.domain.BaseEntity;

public class BidRecord extends BaseEntity {

    public enum BidType {
        MANUAL,    // Người dùng tự đặt giá
        AUTO       // Hệ thống auto-bid thay mặt người dùng
    }

    private int           bidId;
    private int           auctionId;
    private int           bidderId;
    private double        bidAmount;
    private LocalDateTime bidTime;
    private BidType       bidType;
    private boolean       isWinningBid;  // Có phải bid thắng cuộc không
    private String        note;          // Ghi chú tuỳ chọn (vd: "Auto-bid triggered")

    // ─── Constructors ────────────────────────────────────────────────────────

    public BidRecord() {
        this.bidTime     = LocalDateTime.now();
        this.bidType     = BidType.MANUAL;
        this.isWinningBid = false;
    }

    public BidRecord(int auctionId, int bidderId, double bidAmount) {
        this();
        this.auctionId = auctionId;
        this.bidderId  = bidderId;
        this.bidAmount = bidAmount;
    }

    public BidRecord(int auctionId, int bidderId, double bidAmount, BidType bidType) {
        this(auctionId, bidderId, bidAmount);
        this.bidType = bidType;
        if (bidType == BidType.AUTO) {
            this.note = "Auto-bid triggered by system";
        }
    }

    // ─── Business Logic ──────────────────────────────────────────────────────

    public boolean isAutoBid() {
        return bidType == BidType.AUTO;
    }

    public void markAsWinning() {
        this.isWinningBid = true;
    }

    public void unmarkAsWinning() {
        this.isWinningBid = false;
    }

    // ─── Getters & Setters ───────────────────────────────────────────────────

    public int getBidId()                           { return bidId; }
    public void setBidId(int bidId)                 { this.bidId = bidId; }

    public int getAuctionId()                       { return auctionId; }
    public void setAuctionId(int auctionId)         { this.auctionId = auctionId; }

    public int getBidderId()                        { return bidderId; }
    public void setBidderId(int bidderId)           { this.bidderId = bidderId; }

    public double getBidAmount()                    { return bidAmount; }
    public void setBidAmount(double bidAmount)      { this.bidAmount = bidAmount; }

    public LocalDateTime getBidTime()               { return bidTime; }
    public void setBidTime(LocalDateTime bidTime)   { this.bidTime = bidTime; }

    public BidType getBidType()                     { return bidType; }
    public void setBidType(BidType bidType)         { this.bidType = bidType; }

    public boolean isWinningBid()                   { return isWinningBid; }
    public void setWinningBid(boolean winningBid)   { isWinningBid = winningBid; }

    public String getNote()                         { return note; }
    public void setNote(String note)                { this.note = note; }

    @Override
    public String toString() {
        return String.format(
                "BidRecord{bidId=%d, auctionId=%d, bidderId=%d, amount=%.0f, type=%s, time=%s}",
                bidId, auctionId, bidderId, bidAmount, bidType, bidTime
        );
    }
}