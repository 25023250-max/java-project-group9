package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.WalletTransaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class WalletTransactionDao extends JdbcSupport {
    public List<WalletTransaction> findAll() {
        String sql = "SELECT * FROM wallet_transactions ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<WalletTransaction> transactions = new ArrayList<>();
            while (rs.next()) {
                transactions.add(map(rs));
            }
            return transactions;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc giao dich vi.", e);
        }
    }

    public List<WalletTransaction> findByUserId(String userId) {
        String sql = "SELECT * FROM wallet_transactions WHERE user_id = ? ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                List<WalletTransaction> transactions = new ArrayList<>();
                while (rs.next()) {
                    transactions.add(map(rs));
                }
                return transactions;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc giao dich vi cua user " + userId, e);
        }
    }

    public void insert(WalletTransaction transaction) {
        String sql = """
                INSERT INTO wallet_transactions (id, user_id, type, amount, description, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, transaction.getId());
            statement.setString(2, transaction.getUserId());
            statement.setString(3, transaction.getType().name());
            statement.setLong(4, transaction.getAmount());
            statement.setString(5, transaction.getDescription());
            setDateTime(statement, 6, transaction.getCreatedAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc giao dich vi " + transaction.getId(), e);
        }
    }

    private WalletTransaction map(ResultSet rs) throws SQLException {
        return new WalletTransaction(
                rs.getString("id"),
                rs.getString("user_id"),
                enumValue(DomainEnums.WalletTransactionType.class, rs.getString("type")),
                rs.getLong("amount"),
                rs.getString("description"),
                dateTime(rs, "created_at")
        );
    }
}
