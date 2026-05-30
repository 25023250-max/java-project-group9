package com.biddingapp.client.view;

import com.biddingapp.client.SocketClient;
import com.biddingapp.common.NetworkConfig;

public class Launcher {
    public static SocketClient socketClient;
    public static String currentUserId = "";
    public static String currentUsername = "";
    public static String currentRole = "";

    public static void main(String[] args) {
        socketClient = new SocketClient(NetworkConfig.serverHost(), NetworkConfig.serverPort());
        HelloApplication.main(args);
    }
}
