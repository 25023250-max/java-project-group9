package com.biddingapp.server.dao;

import com.biddingapp.common.domain.product.Item;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ItemDAO {

    // INSERT ITEM
    public void insertItem(Item item) {

        String sql =
                "INSERT INTO items(name, starting_price, category) " +
                        "VALUES (?, ?, ?)";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setString(
                    1,
                    item.getName()
            );

            stmt.setDouble(
                    2,
                    item.getStartingPrice()
            );

            stmt.setString(
                    3,
                    item.getCategory()
            );

            stmt.executeUpdate();

            System.out.println(
                    "Item inserted successfully!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }

    // GET ALL ITEMS
    public List<String> getAllItems() {

        List<String> items =
                new ArrayList<>();

        String sql =
                "SELECT * FROM items";

        try (
                Connection conn =
                        DBConnection.getConnection();

                Statement stmt =
                        conn.createStatement();

                ResultSet rs =
                        stmt.executeQuery(sql)
        ) {

            while (rs.next()) {

                String info =
                        rs.getInt("id") + " - " +
                                rs.getString("name") + " - " +
                                rs.getDouble("starting_price") + " - " +
                                rs.getString("category");

                items.add(info);
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return items;
    }

    // DELETE ITEM
    public void deleteItem(int id) {

        String sql =
                "DELETE FROM items WHERE id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, id);

            stmt.executeUpdate();

            System.out.println(
                    "Item deleted successfully!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }
}