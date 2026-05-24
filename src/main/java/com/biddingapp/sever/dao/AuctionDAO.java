package com.biddingapp.sever.dao;

import com.biddingapp.common.domain.auction.Auction; // Import từ common

public interface AuctionDAO {
    Auction getAuctionById(int auctionId);
    void updateAuction(Auction auction);
}