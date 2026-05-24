package com.biddingapp.database.dao;

import com.biddingapp.database.DatabaseConnection;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Order;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class OrderDao extends JdbcSupport {
    public List<Order> findAll() {
        String sql = "SELECT * FROM orders ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Order> orders = new ArrayList<>();
            while (rs.next()) {
                orders.add(map(rs));
            }
            return orders;
        } catch (SQLException e) {
            throw new IllegalStateException("Khong doc duoc don hang.", e);
        }
    }

    public Optional<Order> findById(String id) {
        String sql = "SELECT * FROM orders WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong tim duoc don hang " + id, e);
        }
    }

    public Optional<Order> findByAuctionId(String auctionId) {
        String sql = "SELECT * FROM orders WHERE auction_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, auctionId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Khong tim duoc don hang theo phien " + auctionId, e);
        }
    }

    public void insert(Order order) {
        String sql = """
                INSERT INTO orders
                (id, auction_id, seller_id, buyer_id, final_price, payment_status,
                 shipping_status, order_status, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, order.getId());
            statement.setString(2, order.getAuctionId());
            statement.setString(3, order.getSellerId());
            statement.setString(4, order.getBuyerId());
            statement.setLong(5, order.getFinalPrice());
            statement.setString(6, order.getPaymentStatus().name());
            statement.setString(7, order.getShippingStatus().name());
            statement.setString(8, order.getOrderStatus().name());
            setDateTime(statement, 9, order.getCreatedAt());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong them duoc don hang " + order.getId(), e);
        }
    }

    public void save(Order order) {
        if (findById(order.getId()).isPresent()) {
            update(order);
        } else {
            insert(order);
        }
    }

    public void update(Order order) {
        String sql = """
                UPDATE orders
                SET seller_id = ?, buyer_id = ?, final_price = ?, payment_status = ?,
                    shipping_status = ?, order_status = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, order.getSellerId());
            statement.setString(2, order.getBuyerId());
            statement.setLong(3, order.getFinalPrice());
            statement.setString(4, order.getPaymentStatus().name());
            statement.setString(5, order.getShippingStatus().name());
            statement.setString(6, order.getOrderStatus().name());
            statement.setString(7, order.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Khong cap nhat duoc don hang " + order.getId(), e);
        }
    }

    private Order map(ResultSet rs) throws SQLException {
        return new Order(
                rs.getString("id"),
                rs.getString("auction_id"),
                rs.getString("seller_id"),
                rs.getString("buyer_id"),
                rs.getLong("final_price"),
                enumValue(DomainEnums.PaymentStatus.class, rs.getString("payment_status")),
                enumValue(DomainEnums.ShippingStatus.class, rs.getString("shipping_status")),
                enumValue(DomainEnums.OrderStatus.class, rs.getString("order_status")),
                dateTime(rs, "created_at")
        );
    }
}
