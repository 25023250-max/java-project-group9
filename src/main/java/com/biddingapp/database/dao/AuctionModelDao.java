package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.Auction;
import com.biddingapp.model.DomainEnums;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AuctionModelDao extends JdbcSupport {
    public List<Auction> findAll() {
        String sql = "SELECT * FROM auctions ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Auction> auctions = new ArrayList<>();
            while (rs.next()) {
                auctions.add(map(rs));
            }
            return auctions;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc phien dau gia.", e);
        }
    }

    public Optional<Auction> findById(String id) {
        String sql = "SELECT * FROM auctions WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong tim duoc phien dau gia " + id, e);
        }
    }

    public Optional<Auction> findByProductId(String productId) {
        String sql = "SELECT * FROM auctions WHERE product_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, productId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong tim duoc phien theo san pham " + productId, e);
        }
    }

    public void insert(Auction auction) {
        String sql = """
                INSERT INTO auctions
                (id, product_id, start_price, current_price, min_step, start_time, end_time, status,
                 winner_id, leading_bidder_id, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fill(statement, auction);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc phien dau gia " + auction.getId(), e);
        }
    }

    public void save(Auction auction) {
        if (findById(auction.getId()).isPresent()) {
            update(auction);
        } else {
            insert(auction);
        }
    }

    public void update(Auction auction) {
        String sql = """
                UPDATE auctions
                SET product_id = ?, start_price = ?, current_price = ?, min_step = ?, start_time = ?, end_time = ?,
                    status = ?, winner_id = ?, leading_bidder_id = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, auction.getProductId());
            statement.setLong(2, auction.getStartPrice());
            statement.setLong(3, auction.getCurrentPrice());
            statement.setLong(4, auction.getMinStep());
            setDateTime(statement, 5, auction.getStartTime());
            setDateTime(statement, 6, auction.getEndTime());
            statement.setString(7, auction.getStatus().name());
            statement.setString(8, auction.getWinnerId());
            statement.setString(9, auction.getLeadingBidderId());
            statement.setString(10, auction.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong cap nhat duoc phien dau gia " + auction.getId(), e);
        }
    }

    private void fill(PreparedStatement statement, Auction auction) throws SQLException {
        statement.setString(1, auction.getId());
        statement.setString(2, auction.getProductId());
        statement.setLong(3, auction.getStartPrice());
        statement.setLong(4, auction.getCurrentPrice());
        statement.setLong(5, auction.getMinStep());
        setDateTime(statement, 6, auction.getStartTime());
        setDateTime(statement, 7, auction.getEndTime());
        statement.setString(8, auction.getStatus().name());
        statement.setString(9, auction.getWinnerId());
        statement.setString(10, auction.getLeadingBidderId());
        setDateTime(statement, 11, auction.getCreatedAt());
    }

    private Auction map(ResultSet rs) throws SQLException {
        return new Auction(
                rs.getString("id"),
                rs.getString("product_id"),
                rs.getLong("start_price"),
                rs.getLong("current_price"),
                rs.getLong("min_step"),
                dateTime(rs, "start_time"),
                dateTime(rs, "end_time"),
                enumValue(DomainEnums.AuctionStatus.class, rs.getString("status")),
                rs.getString("winner_id"),
                rs.getString("leading_bidder_id"),
                dateTime(rs, "created_at")
        );
    }
}
