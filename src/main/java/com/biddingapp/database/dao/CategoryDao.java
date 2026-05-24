package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoryDao extends JdbcSupport {
    public List<Category> findAll() {
        String sql = "SELECT * FROM categories ORDER BY name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Category> categories = new ArrayList<>();
            while (rs.next()) {
                categories.add(map(rs));
            }
            return categories;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc danh muc.", e);
        }
    }

    public Optional<Category> findById(String id) {
        String sql = "SELECT * FROM categories WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong tim duoc danh muc " + id, e);
        }
    }

    public void insert(Category category) {
        String sql = "INSERT INTO categories (id, name, description, created_at) VALUES (?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category.getId());
            statement.setString(2, category.getName());
            statement.setString(3, category.getDescription());
            setDateTime(statement, 4, category.getCreatedAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc danh muc " + category.getId(), e);
        }
    }

    public void save(Category category) {
        if (findById(category.getId()).isPresent()) {
            String sql = "UPDATE categories SET name = ?, description = ? WHERE id = ?";
            try (Connection connection = DatabaseConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, category.getName());
                statement.setString(2, category.getDescription());
                statement.setString(3, category.getId());
                statement.executeUpdate();
            } catch (SQLException e) {
                throw new IllegalStateException("Khong cap nhat duoc danh muc " + category.getId(), e);
            }
        } else {
            insert(category);
        }
    }

    private Category map(ResultSet rs) throws SQLException {
        return new Category(
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("description"),
                dateTime(rs, "created_at")
        );
    }
}
