package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.Bid;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BidDao extends JdbcSupport {
    public List<Bid> findAll() {
        String sql = "SELECT * FROM bids ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Bid> bids = new ArrayList<>();
            while (rs.next()) {
                bids.add(map(rs));
            }
            return bids;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc lich su bid.", e);
        }
    }

    public List<Bid> findByAuctionId(String auctionId) {
        String sql = "SELECT * FROM bids WHERE auction_id = ? ORDER BY amount DESC, created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, auctionId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Bid> bids = new ArrayList<>();
                while (rs.next()) {
                    bids.add(map(rs));
                }
                return bids;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc bid cua phien " + auctionId, e);
        }
    }

    public Optional<Bid> highestBid(String auctionId) {
        String sql = "SELECT * FROM bids WHERE auction_id = ? ORDER BY amount DESC, created_at ASC LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, auctionId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong tim duoc bid cao nhat cua phien " + auctionId, e);
        }
    }

    public long countByAuctionId(String auctionId) {
        String sql = "SELECT COUNT(*) FROM bids WHERE auction_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, auctionId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong dem duoc bid cua phien " + auctionId, e);
        }
    }

    public void insert(Bid bid) {
        String sql = "INSERT INTO bids (id, auction_id, bidder_id, amount, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bid.getId());
            statement.setString(2, bid.getAuctionId());
            statement.setString(3, bid.getBidderId());
            statement.setLong(4, bid.getAmount());
            setDateTime(statement, 5, bid.getCreatedAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc bid " + bid.getId(), e);
        }
    }

    private Bid map(ResultSet rs) throws SQLException {
        return new Bid(
                rs.getString("id"),
                rs.getString("auction_id"),
                rs.getString("bidder_id"),
                rs.getLong("amount"),
                dateTime(rs, "created_at")
        );
    }
}
