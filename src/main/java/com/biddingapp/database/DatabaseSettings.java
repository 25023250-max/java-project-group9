package com.biddingapp.database;

public final class DatabaseSettings {
    private DatabaseSettings() {
    }

    public static boolean isEnabled() {
        String property = System.getProperty("biddingapp.useDatabase");
        if (property != null) {
            return Boolean.parseBoolean(property);
        }

        String env = System.getenv("BIDDINGAPP_USE_DATABASE");
        return env == null || Boolean.parseBoolean(env);
    }
}
