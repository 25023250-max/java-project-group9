package com.biddingapp.common.domain.auction;

import com.biddingapp.common.domain.BaseEntity;

import java.time.LocalDateTime;

public class BidRecord extends BaseEntity {

    private int auctionId;

    private int bidderId;

    private double bidAmount;

    private LocalDateTime bidTime;

    public BidRecord() {}

    public BidRecord(
            int auctionId,
            int bidderId,
            double bidAmount
    ) {

        super();

        this.auctionId = auctionId;

        this.bidderId = bidderId;

        this.bidAmount = bidAmount;

        this.bidTime = LocalDateTime.now();
    }

    public int getAuctionId() {

        return auctionId;
    }

    public void setAuctionId(int auctionId) {

        this.auctionId = auctionId;
    }

    public int getBidderId() {

        return bidderId;
    }

    public void setBidderId(int bidderId) {

        this.bidderId = bidderId;
    }

    public double getBidAmount() {

        return bidAmount;
    }

    public void setBidAmount(double bidAmount) {

        this.bidAmount = bidAmount;
    }

    public LocalDateTime getBidTime() {

        return bidTime;
    }

    public void setBidTime(LocalDateTime bidTime) {

        this.bidTime = bidTime;
    }
}