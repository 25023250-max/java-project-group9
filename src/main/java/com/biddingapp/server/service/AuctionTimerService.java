package com.biddingapp.server.service;

import com.biddingapp.common.dto.MessageDTO;
import com.biddingapp.server.MainServer;
import com.biddingapp.common.domain.auction.Auction;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AuctionTimerService {
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public void startChecking() {
        System.out.println("[TIMER] Hệ thống giám sát thời gian đấu giá đã kích hoạt...");

        // Cứ mỗi 1 giây quét kiểm tra các phiên một lần
        scheduler.scheduleAtFixedRate(() -> {
            try {
                checkAndCloseAuctions();
            } catch (Exception e) {
                System.err.println("[LỖI TIMER]: " + e.getMessage());
            }
        }, 0, 1, TimeUnit.SECONDS);
    }

    private void checkAndCloseAuctions() {
        /*
         * LOGIC THỰC TẾ KHI KẾT HỢP VỚI THÀNH VIÊN 3 (DATABASE):
         * Bạn sẽ gọi hàm: List<Auction> ongoingAuctions = auctionDAO.getOngoingAuctions();
         * Duyệt qua từng phiên: if (auction.isExpired()) { ... chốt đơn ... }
         */

        // ĐOẠN GIẢ LẬP ĐỂ TEST (Khi chưa kết nối DB thật):
        boolean targetExpired = false; // Đổi thành true để test thử trên Console nếu muốn

        if (targetExpired) {
            // Giả lập tạo 1 Object đấu giá bị hết hạn
            Auction expiredAuction = new Auction();
            expiredAuction.setItemId(101);
            expiredAuction.setStatus(Auction.Status.FINISHED); // Chuyển trạng thái sang FINISHED
            expiredAuction.setWinnerId(999); // ID người thắng cuộc

            // Phát loa báo cho toàn bộ các Client JavaFX (Thành viên 2) đóng màn hình
            MainServer.broadcast(new MessageDTO("AUCTION_FINISHED", expiredAuction));
            System.out.println("[TIMER] Đã tự động đóng phiên đấu giá của vật phẩm ID: " + expiredAuction.getItemId());
        }
    }

    public void stop() {
        scheduler.shutdown();
    }
}