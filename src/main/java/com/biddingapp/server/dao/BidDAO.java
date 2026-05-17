package com.biddingapp.server.dao;

import com.biddingapp.common.domain.auction.BidRecord;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BidDAO {

    // PLACE BID
    public void placeBid(BidRecord bid) {

        String sql =
                "INSERT INTO bids(" +
                        "auction_id, bidder_id, bid_amount, bid_time" +
                        ") VALUES (?, ?, ?, ?)";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(
                    1,
                    bid.getAuctionId()
            );

            stmt.setInt(
                    2,
                    bid.getBidderId()
            );

            stmt.setDouble(
                    3,
                    bid.getBidAmount()
            );

            stmt.setTimestamp(
                    4,
                    Timestamp.valueOf(
                            bid.getBidTime()
                    )
            );

            stmt.executeUpdate();

            System.out.println(
                    "Bid placed successfully!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }

    // GET BIDS BY AUCTION
    public List<BidRecord> getBidsByAuction(
            int auctionId
    ) {

        List<BidRecord> bids =
                new ArrayList<>();

        String sql =
                "SELECT * FROM bids " +
                        "WHERE auction_id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, auctionId);

            ResultSet rs =
                    stmt.executeQuery();

            while (rs.next()) {

                BidRecord bid =
                        new BidRecord();

                bid.setId(
                        rs.getInt("id")
                );

                bid.setAuctionId(
                        rs.getInt("auction_id")
                );

                bid.setBidderId(
                        rs.getInt("bidder_id")
                );

                bid.setBidAmount(
                        rs.getDouble("bid_amount")
                );

                bid.setBidTime(
                        rs.getTimestamp("bid_time")
                                .toLocalDateTime()
                );

                bids.add(bid);
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return bids;
    }

    // GET HIGHEST BID
    public double getHighestBid(int auctionId) {

        String sql =
                "SELECT MAX(bid_amount) AS highest_bid " +
                        "FROM bids WHERE auction_id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, auctionId);

            ResultSet rs =
                    stmt.executeQuery();

            if (rs.next()) {

                return rs.getDouble(
                        "highest_bid"
                );
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return 0;
    }

    // DELETE BID
    public void deleteBid(int id) {

        String sql =
                "DELETE FROM bids WHERE id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, id);

            stmt.executeUpdate();

            System.out.println(
                    "Bid deleted successfully!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }
}