package nhom9.domain.auction;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;//

public class Auction extends BaseEntity {
    private int itemId;
    private int sellerId;
    private double startPrice;
    private double currentPrice;
    private double minBidStep; // Bước giá tối thiểu
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status; // PENDING, ONGOING, FINISHED, CANCELLED
    private int winnerId;

    // Danh sách các lượt thầu (để quản lý BidRecord)
    private List<BidRecord> bidHistory;

    public Auction() {
        this.bidHistory = new ArrayList<>();
        this.status = "PENDING";//
    }

    // Các Getter và Setter
    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public double getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(double currentPrice) { this.currentPrice = currentPrice; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    // Phương thức kiểm tra phiên đấu giá đã kết thúc chưa
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(endTime);
    }
}