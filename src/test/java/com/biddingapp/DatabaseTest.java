package com.biddingapp;

import com.biddingapp.common.domain.account.Bidder;
import com.biddingapp.common.domain.auction.Auction;
import com.biddingapp.common.domain.auction.BidRecord;
import com.biddingapp.common.domain.product.Electronics;
import com.biddingapp.server.dao.AuctionDAO;
import com.biddingapp.server.dao.BidDAO;
import com.biddingapp.server.dao.ItemDAO;
import com.biddingapp.server.dao.UserDAO;

import java.time.LocalDateTime;

public class DatabaseTest {

    public static void main(String[] args) {

        // =========================
        // USER DAO TEST
        // =========================
        UserDAO userDAO = new UserDAO();

        Bidder bidder = new Bidder(
                "minh",
                "123456",
                5000,
                "Ha Noi"
        );

        userDAO.insertUser(bidder);

        System.out.println("User inserted successfully!");
        System.out.println("UserDAO test completed!");



        // =========================
        // ITEM DAO TEST
        // =========================
        ItemDAO itemDAO = new ItemDAO();

        Electronics laptop = new Electronics(
                "Gaming Laptop",
                1500,
                "Dell",
                24
        );

        itemDAO.insertItem(laptop);

        System.out.println("Item inserted successfully!");
        System.out.println("ItemDAO test completed!");



        // =========================
        // AUCTION DAO TEST
        // =========================
        AuctionDAO auctionDAO = new AuctionDAO();

        Auction auction = new Auction(
                1, // item_id
                1, // seller_id
                1500,
                50,
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(1)
        );

        auctionDAO.createAuction(auction);

        System.out.println("Auction created successfully!");
        System.out.println("AuctionDAO test completed!");



        // =========================
        // BID DAO TEST
        // =========================
        BidDAO bidDAO = new BidDAO();

        BidRecord bid = new BidRecord(
                1, // auction_id
                1, // bidder_id
                1600
        );

        bidDAO.placeBid(bid);

        System.out.println("Bid placed successfully!");
        System.out.println("BidDAO test completed!");



        // =========================
        // GET HIGHEST BID TEST
        // =========================
        double highestBid = bidDAO.getHighestBid(1);

        System.out.println("Highest bid: " + highestBid);



        System.out.println("\nALL TESTS COMPLETED!");
    }
}