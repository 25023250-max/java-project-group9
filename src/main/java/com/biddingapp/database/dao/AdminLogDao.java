package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.AdminLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AdminLogDao extends JdbcSupport {
    public List<AdminLog> findAll() {
        String sql = "SELECT * FROM admin_logs ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<AdminLog> logs = new ArrayList<>();
            while (rs.next()) {
                logs.add(map(rs));
            }
            return logs;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc admin log.", e);
        }
    }

    public void insert(AdminLog log) {
        String sql = "INSERT INTO admin_logs (id, admin_id, action, description, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, log.getId());
            statement.setString(2, log.getAdminId());
            statement.setString(3, log.getAction());
            statement.setString(4, log.getDescription());
            setDateTime(statement, 5, log.getCreatedAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc admin log " + log.getId(), e);
        }
    }

    private AdminLog map(ResultSet rs) throws SQLException {
        return new AdminLog(
                rs.getString("id"),
                rs.getString("admin_id"),
                rs.getString("action"),
                rs.getString("description"),
                dateTime(rs, "created_at")
        );
    }
}
