package com.biddingapp.server.dao;

import com.biddingapp.common.domain.auction.Auction;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuctionDAO {

    // CREATE AUCTION
    public void createAuction(Auction auction) {

        String sql =
                "INSERT INTO auctions(" +
                        "item_id, seller_id, start_price, " +
                        "current_price, min_bid_step, " +
                        "start_time, end_time, status" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(
                    1,
                    auction.getItemId()
            );

            stmt.setInt(
                    2,
                    auction.getSellerId()
            );

            stmt.setDouble(
                    3,
                    auction.getStartPrice()
            );

            stmt.setDouble(
                    4,
                    auction.getCurrentPrice()
            );

            stmt.setDouble(
                    5,
                    auction.getMinBidStep()
            );

            stmt.setTimestamp(
                    6,
                    Timestamp.valueOf(
                            auction.getStartTime()
                    )
            );

            stmt.setTimestamp(
                    7,
                    Timestamp.valueOf(
                            auction.getEndTime()
                    )
            );

            stmt.setString(
                    8,
                    auction.getStatus().name()
            );

            stmt.executeUpdate();

            System.out.println(
                    "Auction created successfully!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }

    // GET AUCTION BY ID
    public Auction getAuctionById(int id) {

        String sql =
                "SELECT * FROM auctions WHERE id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, id);

            ResultSet rs =
                    stmt.executeQuery();

            if (rs.next()) {

                Auction auction =
                        new Auction();

                auction.setId(
                        rs.getInt("id")
                );

                auction.setItemId(
                        rs.getInt("item_id")
                );

                auction.setSellerId(
                        rs.getInt("seller_id")
                );

                auction.setStartPrice(
                        rs.getDouble("start_price")
                );

                auction.setCurrentPrice(
                        rs.getDouble("current_price")
                );

                auction.setMinBidStep(
                        rs.getDouble("min_bid_step")
                );

                auction.setStartTime(
                        rs.getTimestamp("start_time")
                                .toLocalDateTime()
                );

                auction.setEndTime(
                        rs.getTimestamp("end_time")
                                .toLocalDateTime()
                );

                auction.setStatus(
                        Auction.Status.valueOf(
                                rs.getString("status")
                        )
                );

                return auction;
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return null;
    }

    // GET ALL AUCTIONS
    public List<Auction> getAllAuctions() {

        List<Auction> auctions =
                new ArrayList<>();

        String sql =
                "SELECT * FROM auctions";

        try (
                Connection conn =
                        DBConnection.getConnection();

                Statement stmt =
                        conn.createStatement();

                ResultSet rs =
                        stmt.executeQuery(sql)
        ) {

            while (rs.next()) {

                Auction auction =
                        new Auction();

                auction.setId(
                        rs.getInt("id")
                );

                auction.setItemId(
                        rs.getInt("item_id")
                );

                auction.setSellerId(
                        rs.getInt("seller_id")
                );

                auction.setStartPrice(
                        rs.getDouble("start_price")
                );

                auction.setCurrentPrice(
                        rs.getDouble("current_price")
                );

                auction.setMinBidStep(
                        rs.getDouble("min_bid_step")
                );

                auction.setStartTime(
                        rs.getTimestamp("start_time")
                                .toLocalDateTime()
                );

                auction.setEndTime(
                        rs.getTimestamp("end_time")
                                .toLocalDateTime()
                );

                auction.setStatus(
                        Auction.Status.valueOf(
                                rs.getString("status")
                        )
                );

                auctions.add(auction);
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return auctions;
    }

    // UPDATE CURRENT PRICE
    public void updateCurrentPrice(
            int auctionId,
            double newPrice
    ) {

        String sql =
                "UPDATE auctions " +
                        "SET current_price = ? " +
                        "WHERE id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setDouble(1, newPrice);

            stmt.setInt(2, auctionId);

            stmt.executeUpdate();

            System.out.println(
                    "Auction price updated!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }

    // DELETE AUCTION
    public void deleteAuction(int id) {

        String sql =
                "DELETE FROM auctions WHERE id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, id);

            stmt.executeUpdate();

            System.out.println(
                    "Auction deleted successfully!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }
}