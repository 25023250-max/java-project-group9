package com.biddingapp.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/duanlon?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Bangkok";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url(), user(), password());
    }

    public static String targetDescription() {
        return url() + " (user=" + user() + ")";
    }

    private static String url() {
        return setting("biddingapp.db.url", "BIDDINGAPP_DB_URL", DEFAULT_URL);
    }

    private static String user() {
        return setting("biddingapp.db.user", "BIDDINGAPP_DB_USER", DEFAULT_USER);
    }

    private static String password() {
        return setting("biddingapp.db.password", "BIDDINGAPP_DB_PASSWORD", DEFAULT_PASSWORD);
    }

    private static String setting(String propertyName, String envName, String fallback) {
        String fromProperty = System.getProperty(propertyName);
        if (fromProperty != null && !fromProperty.isBlank()) {
            return fromProperty;
        }

        String fromEnv = System.getenv(envName);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }

        return fallback;
    }
}
