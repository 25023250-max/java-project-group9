package com.biddingapp.server.service;

import com.biddingapp.server.dao.AuctionDAO;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AuctionExpiryTask {
    private final AuctionDAO auctionDAO;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public AuctionExpiryTask(AuctionDAO auctionDAO) {
        this.auctionDAO = auctionDAO;
    }

    public void start() {
        // Cứ 5 giây chạy 1 lần
        scheduler.scheduleAtFixedRate(() -> {
            try {
                // Giả sử bạn nhờ bạn làm DB viết hàm getExpiredAuctions()
                // List<Auction> expiredAuctions = auctionDAO.getExpiredAuctions();
                // for(Auction a : expiredAuctions) {
                //     a.setStatus(Auction.Status.FINISHED);
                //     auctionDAO.updateAuction(a);
                //     System.out.println("Đã tự động đóng phiên đấu giá: " + a.getId());
                // }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, 5, TimeUnit.SECONDS);
    }

    public void stop() {
        scheduler.shutdown();
    }
}
