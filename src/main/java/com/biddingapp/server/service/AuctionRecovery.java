package com.biddingapp.server.service;

import com.biddingapp.model.Auction;
import com.biddingapp.model.Bid;
import com.biddingapp.model.DomainEnums;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class AuctionRecovery {
    private AuctionRecovery() {
    }

    public static int remainingSeconds(Auction auction, LocalDateTime now) {
        if (auction.getStatus() != DomainEnums.AuctionStatus.ACTIVE || auction.getEndTime() == null) {
            return 0;
        }
        return (int) Math.max(Duration.between(now, auction.getEndTime()).getSeconds(), 0);
    }

    public static Optional<Bid> leadingBid(String auctionId, List<Bid> bids) {
        return bids.stream()
                .filter(bid -> bid.getAuctionId().equals(auctionId))
                .max(Comparator.comparingLong(Bid::getAmount));
    }
}
