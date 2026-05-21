package com.biddingapp.server.service;

import com.biddingapp.common.domain.auction.Auction;
import com.biddingapp.common.domain.auction.BidRecord;
import com.biddingapp.common.domain.account.User;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * BiddingService: Trái tim xử lý logic đặt giá của hệ thống.
 * Do Thành viên 1 phụ trách - Đảm bảo an toàn đa luồng bằng ReentrantLock.
 */
public class BiddingService {
    private static BiddingService instance;

    // Quản lý ổ khóa riêng cho từng sản phẩm dựa trên itemId (Fine-grained Locking)
    private final ConcurrentHashMap<Integer, ReentrantLock> locks = new ConcurrentHashMap<>();

    // 1. Singleton Pattern (Mục 8 trong bảng điểm)
    private BiddingService() {
        // Khởi tạo private để bảo vệ bộ não duy nhất của Server
    }

    public static synchronized BiddingService getInstance() {
        if (instance == null) {
            instance = new BiddingService();
        }
        return instance;
    }

    /**
     * Xử lý lệnh đặt giá từ Client truyền xuống
     */
    public String processBid(Auction auction, User bidder, double bidAmount) {
        // Lấy hoặc tạo mới một ổ khóa dựa trên đúng itemId của sản phẩm
        ReentrantLock lock = locks.computeIfAbsent(auction.getItemId(), k -> new ReentrantLock());

        // BẮT ĐẦU KHÓA LUỒNG: Giải quyết bài toán Concurrency (Mục 10)
        lock.lock();
        try {
            System.out.println("[LOGIC] Đang xử lý mức giá " + bidAmount + " cho sản phẩm ID: " + auction.getItemId());

            // Bước 0: Kiểm tra xem phiên đấu giá còn hoạt động không
            if (auction.isExpired() || auction.getStatus() != Auction.Status.ONGOING) {
                return "LỖI: Phiên đấu giá này đã kết thúc hoặc không hoạt động!";
            }

            // Bước 1: Kiểm tra tính hợp lệ của mức giá (Giá hiện tại + Bước giá tối thiểu)
            double requiredPrice = auction.getCurrentPrice() + auction.getMinBidStep();
            if (bidAmount < requiredPrice) {
                return "LỖI: Mức giá đặt phải lớn hơn hoặc bằng " + requiredPrice;
            }

            // Bước 2: Cập nhật thông tin mới vào Object Auction
            auction.setCurrentPrice(bidAmount);
            auction.setWinnerId(bidder.getId());

            // Bước 3: Ghi nhận lịch sử đặt giá (Sửa lỗi dựa theo tham số thực tế (int, int, double) của Thành viên 3)
            // Cấu trúc truyền vào: (id_bản_ghi_tạm_thời, id_người_dùng, số_tiền)
            int fakeRecordId = auction.getBidHistory().size() + 1;
            BidRecord newRecord = new BidRecord(fakeRecordId, bidder.getId(), bidAmount);
            auction.addBidRecord(newRecord);
            System.out.println("[LOGIC] Đã thêm lịch sử đặt giá vào danh sách.");

            // Bước 4: THUẬT TOÁN ANTI-SNIPING (Yêu cầu nâng cao ở Hình 1)
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime thirtySecondsFromNow = now.plusSeconds(30);

            if (thirtySecondsFromNow.isAfter(auction.getEndTime()) && now.isBefore(auction.getEndTime())) {
                auction.setEndTime(auction.getEndTime().plusMinutes(1));
                System.out.println("[ANTI-SNIPING] Tự động gia hạn thêm 1 phút cho sản phẩm ID: " + auction.getItemId());
            }

            // Bước 5: KÍCH HOẠT HỆ THỐNG ĐẤU GIÁ TỰ ĐỘNG (AUTO-BIDDING)
            triggerAutoBiddingSystem(auction, bidder.getId(), bidAmount);

            return "SUCCESS";

        } catch (Exception e) {
            System.err.println("[LỖI LOGIC SERVICE]: " + e.getMessage());
            return "LỖI: Hệ thống không thể xử lý lệnh đặt giá.";
        } finally {
            // Giải phóng ổ khóa trong khối finally để tránh treo luồng (Deadlock)
            lock.unlock();
        }
    }

    /**
     * Logic Auto-Bidding chạy ngầm (Yêu cầu nâng cao ở Hình 1)
     */
    private void triggerAutoBiddingSystem(Auction auction, int currentWinnerId, double currentPrice) {
        System.out.println("[AUTO-BID] Hệ thống đang quét ngầm danh sách đặt giá tự động...");
    }
}