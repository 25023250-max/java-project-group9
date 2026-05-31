package com.biddingapp.server.service;

import java.util.PriorityQueue;

public class AutoBiddingEngine {

    private final BiddingService biddingService;

    public AutoBiddingEngine(BiddingService biddingService) {
        this.biddingService = biddingService;
    }

    // Class đại diện cho cấu hình cài đặt Bot của người dùng
    public static class AutoBidConfig implements Comparable<AutoBidConfig> {
        public int userId;
        public double maxBidLimit; // Giới hạn tối đa tài chính của họ
        public double increment;   // Mỗi lần tự động tăng thêm bao nhiêu
        public long registeredAt;  // Thời gian cài đặt Bot (Ai cài trước ưu tiên trước)

        public AutoBidConfig(int userId, double maxBidLimit, double increment, long registeredAt) {
            this.userId = userId;
            this.maxBidLimit = maxBidLimit;
            this.increment = increment;
            this.registeredAt = registeredAt;
        }

        @Override
        public int compareTo(AutoBidConfig other) {
            return Long.compare(this.registeredAt, other.registeredAt);
        }
    }

    // Hàm này được gọi từ BiddingService sau khi có 1 lượt bid thành công
    public void triggerAutoBidding(int auctionId, double currentPrice, int lastBidderId) {
        // 1. Tương lai: Lấy danh sách config từ Database thông qua DAO
        // List<AutoBidConfig> configs = autoBidDAO.getConfigsByAuction(auctionId);

        // Hiện tại: Giả lập PriorityQueue để ưu tiên chạy
        PriorityQueue<AutoBidConfig> botQueue = new PriorityQueue<>();

        while (!botQueue.isEmpty()) {
            AutoBidConfig bot = botQueue.poll();

            // Nếu người vừa đặt giá thành công CHÍNH LÀ chủ của con Bot này -> Bỏ qua
            if (bot.userId == lastBidderId) continue;

            double nextPrice = currentPrice + bot.increment;

            // Kiểm tra xem giá mới có vượt quá giới hạn tài chính của người đó không
            if (nextPrice <= bot.maxBidLimit) {
                try {
                    System.out.println("[AutoBidding] Bot của User " + bot.userId + " tự động trả giá: " + nextPrice);
                    // Bot tự động gọi hàm placeBid (hàm này đã có Lock nên rất an toàn)
                    biddingService.placeBid(bot.userId, auctionId, nextPrice);
                    break; // Dừng lại để BiddingService xử lý, xử lý xong nó sẽ tự trigger lại
                } catch (Exception e) {
                    System.out.println("[AutoBidding] Bot lỗi: " + e.getMessage());
                }
            }
        }
    }
}
