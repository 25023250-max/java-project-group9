package com.biddingapp.sever.controller;

public interface BiddingController {
    void broadcastNewBid(int auctionId, String message);
}
