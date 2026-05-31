package com.biddingapp.server.persistence;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.DomainEnums;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;

public class AuctionSessionRepository {
    @FunctionalInterface
    public interface ConnectionFactory {
        Connection open() throws SQLException;
    }

    public record AuctionSnapshot(String auctionId, long currentPrice, long minStep, String leadingBidderId,
                                  DomainEnums.AuctionStatus status, LocalDateTime endTime) {
    }

    private final ConnectionFactory connections;

    public AuctionSessionRepository() {
        this(DatabaseConnection::getConnection);
    }

    public AuctionSessionRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    public void placeBid(String auctionId, String bidderId, long amount, LocalDateTime endTime) {
        String selectAuction = "SELECT current_price, min_step, status FROM auctions WHERE id = ? FOR UPDATE";
        String selectWallet = "SELECT balance FROM wallets WHERE user_id = ? FOR UPDATE";
        String updateAuction = "UPDATE auctions SET current_price = ?, leading_bidder_id = ?, end_time = ? WHERE id = ?";
        String insertBid = "INSERT INTO bids (id, auction_id, bidder_id, amount, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                AuctionSnapshot auction = lockAuction(connection, selectAuction, auctionId);
                if (auction.status() != DomainEnums.AuctionStatus.ACTIVE) {
                    throw new IllegalStateException("Phien dau gia khong hoat dong");
                }
                if (amount < auction.currentPrice() + auction.minStep()) {
                    throw new IllegalArgumentException("Gia phai >= " + (auction.currentPrice() + auction.minStep()));
                }
                if (amount > lockWalletBalance(connection, selectWallet, bidderId)) {
                    throw new IllegalArgumentException("So du khong du");
                }
                try (PreparedStatement statement = connection.prepareStatement(updateAuction)) {
                    statement.setLong(1, amount);
                    statement.setString(2, bidderId);
                    statement.setTimestamp(3, Timestamp.valueOf(endTime));
                    statement.setString(4, auctionId);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(insertBid)) {
                    statement.setString(1, "b-" + UUID.randomUUID().toString().substring(0, 8));
                    statement.setString(2, auctionId);
                    statement.setString(3, bidderId);
                    statement.setLong(4, amount);
                    statement.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (RuntimeException | SQLException e) {
                connection.rollback();
                if (e instanceof RuntimeException runtimeException) throw runtimeException;
                throw (SQLException) e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong luu duoc bid", e);
        }
    }

    public AuctionSnapshot findAuction(String auctionId) {
        String sql = "SELECT current_price, min_step, leading_bidder_id, status, end_time FROM auctions WHERE id = ?";
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, auctionId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Khong tim thay phien dau gia");
                return new AuctionSnapshot(auctionId, rs.getLong("current_price"), rs.getLong("min_step"),
                        rs.getString("leading_bidder_id"), DomainEnums.AuctionStatus.valueOf(rs.getString("status")),
                        rs.getTimestamp("end_time").toLocalDateTime());
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc phien dau gia", e);
        }
    }

    public long countBids(String auctionId) {
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM bids WHERE auction_id = ?")) {
            statement.setString(1, auctionId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong dem duoc bid", e);
        }
    }

    private AuctionSnapshot lockAuction(Connection connection, String sql, String auctionId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, auctionId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Khong tim thay phien dau gia");
                return new AuctionSnapshot(auctionId, rs.getLong("current_price"), rs.getLong("min_step"), null,
                        DomainEnums.AuctionStatus.valueOf(rs.getString("status")), null);
            }
        }
    }

    private long lockWalletBalance(Connection connection, String sql, String bidderId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bidderId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Khong tim thay vi bidder");
                return rs.getLong("balance");
            }
        }
    }
}
