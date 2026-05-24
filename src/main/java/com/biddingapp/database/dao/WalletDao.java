package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.Wallet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WalletDao extends JdbcSupport {
    public List<Wallet> findAll() {
        String sql = "SELECT * FROM wallets ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Wallet> wallets = new ArrayList<>();
            while (rs.next()) {
                wallets.add(map(rs));
            }
            return wallets;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc vi.", e);
        }
    }

    public Optional<Wallet> findByUserId(String userId) {
        String sql = "SELECT * FROM wallets WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong tim duoc vi cua user " + userId, e);
        }
    }

    public void insert(Wallet wallet) {
        String sql = """
                INSERT INTO wallets
                (id, user_id, balance, frozen_balance, total_deposit, total_withdraw, total_spent, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, wallet.getId());
            statement.setString(2, wallet.getUserId());
            statement.setLong(3, wallet.getBalance());
            statement.setLong(4, wallet.getFrozenBalance());
            statement.setLong(5, wallet.getTotalDeposit());
            statement.setLong(6, wallet.getTotalWithdraw());
            statement.setLong(7, wallet.getTotalSpent());
            setDateTime(statement, 8, wallet.getCreatedAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc vi " + wallet.getId(), e);
        }
    }

    public void save(Wallet wallet) {
        if (findByUserId(wallet.getUserId()).isPresent()) {
            update(wallet);
        } else {
            insert(wallet);
        }
    }

    public void update(Wallet wallet) {
        String sql = """
                UPDATE wallets
                SET balance = ?, frozen_balance = ?, total_deposit = ?, total_withdraw = ?, total_spent = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, wallet.getBalance());
            statement.setLong(2, wallet.getFrozenBalance());
            statement.setLong(3, wallet.getTotalDeposit());
            statement.setLong(4, wallet.getTotalWithdraw());
            statement.setLong(5, wallet.getTotalSpent());
            statement.setString(6, wallet.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong cap nhat duoc vi " + wallet.getId(), e);
        }
    }

    private Wallet map(ResultSet rs) throws SQLException {
        return new Wallet(
                rs.getString("id"),
                rs.getString("user_id"),
                rs.getLong("balance"),
                rs.getLong("frozen_balance"),
                rs.getLong("total_deposit"),
                rs.getLong("total_withdraw"),
                rs.getLong("total_spent"),
                dateTime(rs, "created_at")
        );
    }
}
