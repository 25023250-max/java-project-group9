package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao extends JdbcSupport {
    private static final String SELECT_COLUMNS =
            "id, username, full_name, email, password, phone, address, role, status, created_at";

    public List<User> findAll() {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                users.add(map(rs));
            }
            return users;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc danh sach user: " + e.getMessage(), e);
        }
    }

    public Optional<User> findById(String id) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong truy van duoc user " + id + ": " + e.getMessage(), e);
        }
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE username = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong truy van duoc user " + username + ": " + e.getMessage(), e);
        }
    }

    public Optional<User> findByEmail(String email) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE email = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong truy van duoc email " + email + ": " + e.getMessage(), e);
        }
    }

    public void insert(User user) {
        String sql = """
                INSERT INTO users (id, username, full_name, email, password, phone, address, role, status, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.getId());
            statement.setString(2, user.getUsername());
            statement.setString(3, user.getFullName());
            statement.setString(4, user.getEmail());
            statement.setString(5, user.getPassword());
            statement.setString(6, user.getPhone());
            statement.setString(7, user.getAddress());
            statement.setString(8, user.getRole().name());
            statement.setString(9, user.getStatus().name());
            setDateTime(statement, 10, user.getCreatedAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc user " + user.getId(), e);
        }
    }

    public void save(User user) {
        if (findById(user.getId()).isPresent()) {
            update(user);
        } else {
            insert(user);
        }
    }

    public void update(User user) {
        String sql = """
                UPDATE users
                SET username = ?, full_name = ?, email = ?, password = ?, phone = ?, address = ?, role = ?, status = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.getUsername());
            statement.setString(2, user.getFullName());
            statement.setString(3, user.getEmail());
            statement.setString(4, user.getPassword());
            statement.setString(5, user.getPhone());
            statement.setString(6, user.getAddress());
            statement.setString(7, user.getRole().name());
            statement.setString(8, user.getStatus().name());
            statement.setString(9, user.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong cap nhat duoc user " + user.getId(), e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(
                rs.getString("id"),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("password"),
                rs.getString("phone"),
                rs.getString("address"),
                enumValue(DomainEnums.Role.class, rs.getString("role")),
                enumValue(DomainEnums.UserStatus.class, rs.getString("status")),
                dateTime(rs, "created_at")
        );
    }
}
