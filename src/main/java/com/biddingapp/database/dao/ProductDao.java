package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductDao extends JdbcSupport {
    public List<Product> findAll() {
        String sql = "SELECT * FROM products ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Product> products = new ArrayList<>();
            while (rs.next()) {
                products.add(map(rs));
            }
            return products;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc san pham.", e);
        }
    }

    public Optional<Product> findById(String id) {
        String sql = "SELECT * FROM products WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong tim duoc san pham " + id, e);
        }
    }

    public void insert(Product product) {
        String sql = """
                INSERT INTO products
                (id, seller_id, category_id, name, description, image, image_url, item_condition, status,
                 buy_now_price, shipping_info, buyer_note, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fill(statement, product);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc san pham " + product.getId() + ": " + e.getMessage(), e);
        }
    }

    public void save(Product product) {
        if (findById(product.getId()).isPresent()) {
            update(product);
        } else {
            insert(product);
        }
    }

    public void update(Product product) {
        String sql = """
                UPDATE products
                SET seller_id = ?, category_id = ?, name = ?, description = ?, image = ?, image_url = ?, item_condition = ?,
                    status = ?, buy_now_price = ?, shipping_info = ?, buyer_note = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, product.getSellerId());
            statement.setString(2, product.getCategoryId());
            statement.setString(3, product.getName());
            statement.setString(4, product.getDescription());
            statement.setString(5, null);
            statement.setString(6, product.getImage());
            statement.setString(7, product.getCondition());
            statement.setString(8, product.getStatus().name());
            setLongObject(statement, 9, product.getBuyNowPrice());
            statement.setString(10, product.getShippingInfo());
            statement.setString(11, product.getBuyerNote());
            statement.setString(12, product.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong cap nhat duoc san pham " + product.getId() + ": " + e.getMessage(), e);
        }
    }

    public void deleteById(String id) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong xoa duoc san pham " + id, e);
        }
    }

    private void fill(PreparedStatement statement, Product product) throws SQLException {
        statement.setString(1, product.getId());
        statement.setString(2, product.getSellerId());
        statement.setString(3, product.getCategoryId());
        statement.setString(4, product.getName());
        statement.setString(5, product.getDescription());
        statement.setString(6, null);
        statement.setString(7, product.getImage());
        statement.setString(8, product.getCondition());
        statement.setString(9, product.getStatus().name());
        setLongObject(statement, 10, product.getBuyNowPrice());
        statement.setString(11, product.getShippingInfo());
        statement.setString(12, product.getBuyerNote());
        setDateTime(statement, 13, product.getCreatedAt());
    }

    private Product map(ResultSet rs) throws SQLException {
        Long buyNowPrice = rs.getObject("buy_now_price") == null ? null : rs.getLong("buy_now_price");
        return new Product(
                rs.getString("id"),
                rs.getString("seller_id"),
                rs.getString("category_id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getString("image_url") == null ? rs.getString("image") : rs.getString("image_url"),
                rs.getString("item_condition"),
                enumValue(DomainEnums.ProductStatus.class, rs.getString("status")),
                buyNowPrice,
                rs.getString("shipping_info"),
                rs.getString("buyer_note"),
                dateTime(rs, "created_at")
        );
    }
}
