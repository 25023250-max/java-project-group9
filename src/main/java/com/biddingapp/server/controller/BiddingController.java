package com.biddingapp.server.controller;

public interface BiddingController {
    void broadcastNewBid(int auctionId, String message);
}
