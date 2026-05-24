package com.biddingapp.server.service;

import com.biddingapp.common.domain.auction.Auction;
// Bạn bỏ comment 2 dòng dưới khi DB làm xong class này
// import com.biddingapp.common.domain.auction.BidRecord;
import com.biddingapp.server.dao.AuctionDAO;
// import com.biddingapp.server.dao.BidRecordDAO;
import com.biddingapp.server.controller.BiddingController; // Import Controller để gọi Socket

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public class BiddingService {

    private final ConcurrentHashMap<Integer, ReentrantLock> auctionLocks = new ConcurrentHashMap<>();

    // Các class giao tiếp (Dependency)
    private final AuctionDAO auctionDAO;
    // private final BidRecordDAO bidRecordDAO;
    private final BiddingController biddingController;
    private AutoBiddingEngine autoBiddingEngine;

    // Constructor nhận đầy đủ các "phụ tùng"
    public BiddingService(AuctionDAO auctionDAO,
            /* BidRecordDAO bidRecordDAO, */
                          BiddingContr  oller biddingController) {
        this.auctionDAO = auctionDAO;
        // this.bidRecordDAO = bidRecordDAO;
        this.biddingController = biddingController;
    }

    public void setAutoBiddingEngine(AutoBiddingEngine engine) {
        this.autoBiddingEngine = engine;
    }

    private ReentrantLock getLock(int auctionId) {
        return auctionLocks.computeIfAbsent(auctionId, k -> new ReentrantLock());
    }

    public boolean placeBid(int userId, int auctionId, double amount) throws Exception {
        boolean isSuccess = false; // Biến cờ hiệu để biết có bid thành công không

        ReentrantLock lock = getLock(auctionId);
        lock.lock();

        try {
            // === VÙNG GIAO TIẾP DATABASE (Nhanh và Nguyên tử) ===
            Auction auction = auctionDAO.getAuctionById(auctionId);
            if (auction == null) throw new Exception("Phiên đấu giá không tồn tại!");

            if (auction.getStatus() != Auction.Status.ONGOING) {
                throw new Exception("Phiên đấu giá chưa mở hoặc đã kết thúc!");
            }

            if (auction.isExpired()) {
                auction.setStatus(Auction.Status.FINISHED);
                auctionDAO.updateAuction(auction);
                throw new Exception("Đã hết thời gian đấu giá!");
            }

            double minimumRequired = auction.getCurrentPrice() + auction.getMinBidStep();
            if (amount < minimumRequired) {
                throw new Exception("Giá đặt phải từ " + minimumRequired + " trở lên!");
            }

            // 1. Cập nhật Auction
            auction.setCurrentPrice(amount);
            auction.setWinnerId(userId);

            // 2. Anti-sniping
            long secondsLeft = ChronoUnit.SECONDS.between(LocalDateTime.now(), auction.getEndTime());
            if (secondsLeft <= 30) {
                auction.setEndTime(auction.getEndTime().plusSeconds(60));
                System.out.println("Anti-sniping: Đã gia hạn 60s cho Auction " + auctionId);
            }

            // 3. Lưu vào DB (Cập nhật giá mới)
            auctionDAO.updateAuction(auction);

            // 4. Lưu vào Lịch sử (Để client vẽ Line Chart theo đề bài)
            // bidRecordDAO.insertBid(new BidRecord(userId, auctionId, amount, LocalDateTime.now()));

            isSuccess = true; // Đánh dấu mọi thứ lưu DB đã an toàn

        } finally {
            // Mở khóa LUÔN LUÔN nằm đây.
            // Vừa mở xong là luồng khác có thể vào kiểm tra giá mới ngay lập tức.
            lock.unlock();
        }

        // === VÙNG GIAO TIẾP SOCKET & BOT (Thực hiện SAU khi đã mở khóa) ===
        if (isSuccess) {
            // 5. Gửi Realtime qua Socket (Gọi BiddingController theo đúng UML)
            if (biddingController != null) {
                // Controller sẽ gọi vòng lặp bắn JSON qua OutputStream của các ClientHandler
                String msg = "NewBid|" + auctionId + "|" + amount + "|" + userId;
                biddingController.broadcastNewBid(auctionId, msg);
            }

            // 6. Kích hoạt Auto-Bidding (Để các user khác tự động trả giá)
            if (autoBiddingEngine != null) {
                autoBiddingEngine.triggerAutoBidding(auctionId, amount, userId);
            }
        }

        return isSuccess;
    }
}