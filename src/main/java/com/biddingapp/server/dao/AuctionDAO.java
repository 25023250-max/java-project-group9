package com.biddingapp.server.dao;

import com.biddingapp.common.domain.auction.Auction; // Import từ common

public interface AuctionDAO {
    Auction getAuctionById(int auctionId);
    void updateAuction(Auction auction);
}
