package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Notification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class NotificationDao extends JdbcSupport {
    public List<Notification> findAll() {
        String sql = "SELECT * FROM notifications ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Notification> notifications = new ArrayList<>();
            while (rs.next()) {
                notifications.add(map(rs));
            }
            return notifications;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc thong bao.", e);
        }
    }

    public List<Notification> findByUserId(String userId) {
        String sql = "SELECT * FROM notifications WHERE user_id = ? ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Notification> notifications = new ArrayList<>();
                while (rs.next()) {
                    notifications.add(map(rs));
                }
                return notifications;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc thong bao cua user " + userId, e);
        }
    }

    public long unreadCount(String userId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong dem duoc thong bao chua doc cua user " + userId, e);
        }
    }

    public void insert(Notification notification) {
        String sql = """
                INSERT INTO notifications (id, user_id, title, content, type, is_read, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, notification.getId());
            statement.setString(2, notification.getUserId());
            statement.setString(3, notification.getTitle());
            statement.setString(4, notification.getContent());
            statement.setString(5, notification.getType().name());
            statement.setBoolean(6, notification.isRead());
            setDateTime(statement, 7, notification.getCreatedAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc thong bao " + notification.getId(), e);
        }
    }

    public void updateReadState(String notificationId, boolean read) {
        String sql = "UPDATE notifications SET is_read = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, read);
            statement.setString(2, notificationId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong cap nhat duoc thong bao " + notificationId, e);
        }
    }

    private Notification map(ResultSet rs) throws SQLException {
        return new Notification(
                rs.getString("id"),
                rs.getString("user_id"),
                rs.getString("title"),
                rs.getString("content"),
                enumValue(DomainEnums.NotificationType.class, rs.getString("type")),
                rs.getBoolean("is_read"),
                dateTime(rs, "created_at")
        );
    }
}
