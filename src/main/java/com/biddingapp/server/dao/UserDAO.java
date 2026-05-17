package com.biddingapp.server.dao;

import com.biddingapp.common.domain.account.Bidder;
import com.biddingapp.common.domain.account.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    // CREATE
    public void insertUser(User user) {

        String sql =
                "INSERT INTO users(username, password, role) " +
                        "VALUES (?, ?, ?)";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setString(1, user.getUsername());

            stmt.setString(2, user.getPassword());

            stmt.setString(3, user.getRole().name());

            stmt.executeUpdate();

            System.out.println(
                    "User inserted successfully!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }

    // READ ALL
    public List<User> getAllUsers() {

        List<User> users = new ArrayList<>();

        String sql = "SELECT * FROM users";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql);

                ResultSet rs =
                        stmt.executeQuery()
        ) {

            while (rs.next()) {

                Bidder user = new Bidder();

                user.setId(rs.getInt("id"));

                user.setUsername(
                        rs.getString("username")
                );

                user.setPassword(
                        rs.getString("password")
                );

                user.setRole(
                        User.Role.valueOf(
                                rs.getString("role")
                        )
                );

                users.add(user);
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return users;
    }

    // READ BY ID
    public User getUserById(int id) {

        String sql =
                "SELECT * FROM users WHERE id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, id);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {

                Bidder user = new Bidder();

                user.setId(
                        rs.getInt("id")
                );

                user.setUsername(
                        rs.getString("username")
                );

                user.setPassword(
                        rs.getString("password")
                );

                user.setRole(
                        User.Role.valueOf(
                                rs.getString("role")
                        )
                );

                return user;
            }

        } catch (SQLException e) {

            e.printStackTrace();
        }

        return null;
    }

    // DELETE
    public void deleteUser(int id) {

        String sql =
                "DELETE FROM users WHERE id = ?";

        try (
                Connection conn =
                        DBConnection.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setInt(1, id);

            stmt.executeUpdate();

            System.out.println(
                    "User deleted successfully!"
            );

        } catch (SQLException e) {

            e.printStackTrace();
        }
    }
}