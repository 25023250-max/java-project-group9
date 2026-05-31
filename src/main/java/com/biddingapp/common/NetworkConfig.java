package com.biddingapp.common;

public final class NetworkConfig {
    public static final String DEFAULT_SERVER_HOST = "localhost";
    public static final int DEFAULT_SERVER_PORT = 1234;
    public static final int DEFAULT_IMAGE_PORT = 1235;

    private NetworkConfig() {
    }

    public static String serverHost() {
        return setting("biddingapp.server.host", "BIDDINGAPP_SERVER_HOST", DEFAULT_SERVER_HOST);
    }

    public static int serverPort() {
        String value = setting("biddingapp.server.port", "BIDDINGAPP_SERVER_PORT", String.valueOf(DEFAULT_SERVER_PORT));
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            System.err.println("[NETWORK] Port khong hop le '" + value + "', dung mac dinh " + DEFAULT_SERVER_PORT);
            return DEFAULT_SERVER_PORT;
        }
    }

    public static int imagePort() {
        String value = setting("biddingapp.image.port", "BIDDINGAPP_IMAGE_PORT", String.valueOf(DEFAULT_IMAGE_PORT));
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            System.err.println("[NETWORK] Image port khong hop le '" + value + "', dung mac dinh " + DEFAULT_IMAGE_PORT);
            return DEFAULT_IMAGE_PORT;
        }
    }

    private static String setting(String propertyName, String envName, String fallback) {
        String property = System.getProperty(propertyName);
        if (property != null && !property.isBlank()) {
            return property.trim();
        }

        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }

        return fallback;
    }
}
